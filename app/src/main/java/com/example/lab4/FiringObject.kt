package com.example.lab4

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF

class FiringObject(var x: Float, var y: Float, val vx: Float, val vy: Float) {
    private val paint: Paint = Paint().apply { color = Color.YELLOW }
    val width: Float = 15f
    val height: Float = 30f
    val rect: RectF = RectF(x, y, x + width, y + height)

    fun update() {
        x += vx
        y += vy // vy is negative for upward movement
        rect.set(x, y, x + width, y + height)
    }

    fun draw(canvas: Canvas) {
        canvas.drawRect(rect, paint)
    }

    fun isOffScreen(screenWidth: Int, screenHeight: Int): Boolean {
        return y + height < 0 || x + width < 0 || x > screenWidth
    }
}



