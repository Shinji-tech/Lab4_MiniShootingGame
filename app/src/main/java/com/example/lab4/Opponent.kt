package com.example.lab4

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF

class Opponent(
    var x: Float,
    var y: Float,
    var speed: Float,
    private val bitmap: Bitmap,
    var maxHp: Int = 1,
    var isBoss: Boolean = false
) {
    var hp: Int = maxHp
    val width: Float = bitmap.width.toFloat()
    val height: Float = bitmap.height.toFloat()
    private val rect: RectF = RectF(x, y, x + width, y + height)

    // Exercise 6: Horizontal movement variables
    private var horizontalSpeed: Float = if (isBoss) 5f else (Math.random() * 4 - 2).toFloat()

    private val hbPaintRed = Paint().apply { color = Color.RED }
    private val hbPaintGreen = Paint().apply { color = Color.GREEN }

    fun update(screenWidth: Int) {
        y += speed
        x += horizontalSpeed

        // Bounce off walls (Exercise 6)
        if (x <= 0 || x + width >= screenWidth) {
            horizontalSpeed *= -1
        }

        rect.set(x, y, x + width, y + height)
    }

    fun draw(canvas: Canvas) {
        canvas.drawBitmap(bitmap, null, rect, null)
        drawHealthBar(canvas)
    }

    private fun drawHealthBar(canvas: Canvas) {
        val barWidth = width
        val barHeight = 10f
        val top = y - 20f

        // Background (Red)
        canvas.drawRect(x, top, x + barWidth, top + barHeight, hbPaintRed)
        // Foreground (Green) based on HP percentage
        val hpWidth = (hp.toFloat() / maxHp.toFloat()) * barWidth
        canvas.drawRect(x, top, x + hpWidth, top + barHeight, hbPaintGreen)
    }

    fun getRect(): RectF = rect

    fun isOffScreen(height: Int): Boolean = y > height
}