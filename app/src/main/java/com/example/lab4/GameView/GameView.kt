package com.example.lab4.GameView

import android.content.Context
import android.graphics.*
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.SurfaceHolder
import android.view.SurfaceView
import com.example.lab4.*
import com.example.lab4.Thread.GameThread
import java.util.concurrent.CopyOnWriteArrayList
import kotlin.random.Random

class GameView(context: Context, attrs: AttributeSet? = null) : SurfaceView(context, attrs), SurfaceHolder.Callback {

    // Graphics & Loop
    private val backgroundBitmap: Bitmap = BitmapFactory.decodeResource(resources, R.drawable.galaxy_background)
    private var backgroundScaledBitmap: Bitmap? = null
    private var thread: GameThread? = null

    // Game Entities - Using CopyOnWriteArrayList to prevent ConcurrentModificationException
    private val firingObjects = CopyOnWriteArrayList<FiringObject>()
    private val opponents = CopyOnWriteArrayList<Opponent>()
    
    // Player Spaceship
    private val spaceshipBitmap: Bitmap = BitmapFactory.decodeResource(resources, R.drawable.spaceship)
    private var spaceshipScaledBitmap: Bitmap? = null

    // Resource IDs for the 3 opponent types
    private val opponentResIds = listOf(
        R.drawable.alian,
        R.drawable.rocket,
        R.drawable.rocket_2
    )

    // Exercise 1: High Score Persistence
    private val prefs = context.getSharedPreferences("GamePrefs", Context.MODE_PRIVATE)
    private var score: Int = 0
    private var highScore: Int = prefs.getInt("high_score", 0)

    // Exercise 2: Lives
    private var lives: Int = 3
    private var gameOver: Boolean = false

    // Exercise 3: Player Position
    private var playerX: Float = 500f
    private val playerYOffset = 200f // Distance from bottom

    // Exercise 7: Boss Logic
    private var bossActive = false
    private var nextBossScore = 100 // Spawns every 100 points

    private fun updateHighScore() {
        if (score > highScore) {
            highScore = score
            prefs.edit().putInt("high_score", highScore).apply()
        }
    }
    // Paints
    private val textPaint = Paint().apply {
        color = Color.WHITE
        textSize = 50f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }

    init {
        holder.addCallback(this)
    }

    override fun surfaceCreated(holder: SurfaceHolder) {
        thread = GameThread(holder, this).apply {
            running = true
            start()
        }
    }

    override fun surfaceChanged(holder: SurfaceHolder, f: Int, w: Int, h: Int) {
        backgroundScaledBitmap = Bitmap.createScaledBitmap(backgroundBitmap, w, h, true)
        spaceshipScaledBitmap = Bitmap.createScaledBitmap(spaceshipBitmap, 150, 150, true)
        playerX = w / 2f // Start in middle
    }

    override fun surfaceDestroyed(holder: SurfaceHolder) {
        thread?.running = false
        try {
            thread?.join()
        } catch (e: InterruptedException) {
            e.printStackTrace()
        }
        thread = null
    }

    @Synchronized
    fun update() {
        if (gameOver) return

        // Update Bullets
        firingObjects.forEach { it.update() }
        firingObjects.removeAll { it.isOffScreen(width, height) }

        // Update Opponents
        opponents.forEach { it.update(width) }

        // Exercise 2: Check if enemy reached bottom
        for (opponent in opponents) {
            if (opponent.isOffScreen(height)) {
                if (!opponent.isBoss) {
                    lives--
                    if (lives <= 0) {
                        gameOver = true
                    }
                }
                opponents.remove(opponent)
            }
        }

        // Collision Detection (Exercise 5: HP Logic)
        for (bullet in firingObjects) {
            for (opponent in opponents) {
                if (RectF.intersects(bullet.rect, opponent.getRect())) {
                    opponent.hp--
                    firingObjects.remove(bullet)
                    if (opponent.hp <= 0) {
                        score += if (opponent.isBoss) 50 else 10
                        updateHighScore()
                        opponents.remove(opponent)
                    }
                    break
                }
            }
        }

        // Exercise 7: Boss Spawning
        if (score >= nextBossScore && !bossActive) {
            spawnBoss()
        }

        // Random Regular Spawning
        if (!bossActive && Random.nextFloat() < 0.02) {
            spawnEnemy()
        }

        // Boss Behavior: Spawn minions
        val boss = opponents.find { it.isBoss }
        if (boss != null) {
            if (Random.nextFloat() < 0.03) {
                // Minions use the alien image specifically
                val minionBitmap = BitmapFactory.decodeResource(resources, R.drawable.alian)
                val scaledMinion = Bitmap.createScaledBitmap(minionBitmap, 100, 100, false)
                val minion = Opponent(boss.x + boss.width/2, boss.y + boss.height, 8f, scaledMinion, 1)
                opponents.add(minion)
            }
        } else {
            bossActive = false
        }
    }

    @Synchronized
    private fun spawnEnemy() {
        // Randomly pick one of the 3 opponent images
        val resId = opponentResIds.random()
        val originalBitmap = BitmapFactory.decodeResource(resources, resId)
        val scaledBitmap = Bitmap.createScaledBitmap(originalBitmap, 120, 120, false)
        
        val hp = (1..3).random()
        opponents.add(Opponent(Random.nextFloat() * (width - 120), -120f, 5f, scaledBitmap, hp))
    }

    @Synchronized
    private fun spawnBoss() {
        bossActive = true
        nextBossScore += 200
        val bitmap = BitmapFactory.decodeResource(resources, R.drawable.rocket_2)
        val scaledBoss = Bitmap.createScaledBitmap(bitmap, 300, 300, false)
        opponents.add(Opponent(width / 2f - 150f, 50f, 0f, scaledBoss, 20, true))
    }


    @Synchronized
    override fun draw(canvas: Canvas) {
        super.draw(canvas)
        backgroundScaledBitmap?.let { canvas.drawBitmap(it, 0f, 0f, null) }

        // Exercise 3: Player (Shooter)
        val playerY = height - playerYOffset
        spaceshipScaledBitmap?.let {
            canvas.drawBitmap(it, playerX - it.width / 2f, playerY - it.height / 2f, null)
        }

        opponents.forEach { it.draw(canvas) }
        firingObjects.forEach { it.draw(canvas) }

        // UI Overlay
        canvas.drawText("Score: $score", 50f, 80f, textPaint)
        canvas.drawText("High Score: $highScore", 50f, 140f, textPaint)
        canvas.drawText("Lives: $lives", width - 250f, 80f, textPaint)

        if (gameOver) {
            val p = Paint().apply {
                color = Color.RED
                textSize = 100f
                textAlign = Paint.Align.CENTER
            }
            canvas.drawText("GAME OVER", width/2f, height/2f, p)

            val subTextPaint = Paint(textPaint).apply { textAlign = Paint.Align.CENTER }
            canvas.drawText("Tap to Restart", width/2f, height/2f + 120f, subTextPaint)
        }
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (gameOver) {
            if (event.action == MotionEvent.ACTION_DOWN) resetGame()
            return true
        }

        playerX = event.x

        if (event.action == MotionEvent.ACTION_DOWN) {
            fireBullets()
        }
        return true
    }

    @Synchronized
    private fun fireBullets() {
        val bulletSpeed = -25f
        val startY = height - playerYOffset

        when {
            score < 50 -> {
                firingObjects.add(FiringObject(playerX, startY, 0f, bulletSpeed))
            }
            score < 150 -> {
                firingObjects.add(FiringObject(playerX - 20, startY, -2f, bulletSpeed))
                firingObjects.add(FiringObject(playerX + 20, startY, 2f, bulletSpeed))
            }
            else -> {
                firingObjects.add(FiringObject(playerX, startY, 0f, bulletSpeed))
                firingObjects.add(FiringObject(playerX - 40, startY, -5f, bulletSpeed))
                firingObjects.add(FiringObject(playerX + 40, startY, 5f, bulletSpeed))
            }
        }
    }

    @Synchronized
    private fun resetGame() {
        score = 0
        lives = 3
        gameOver = false
        bossActive = false
        nextBossScore = 100
        firingObjects.clear()
        opponents.clear()
    }
}
