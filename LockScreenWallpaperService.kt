package com.abhinav.koreanwords

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.Typeface
import android.service.wallpaper.WallpaperService
import android.view.SurfaceHolder
import java.io.File
import kotlin.random.Random

class LockScreenWallpaperService : WallpaperService() {
    override fun onCreateEngine(): Engine = WordEngine()

    inner class WordEngine : Engine() {
        private val prefs = getSharedPreferences("lock_word_wallpaper", Context.MODE_PRIVATE)
        private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create("sans-serif", Typeface.NORMAL)
            setShadowLayer(8f, 0f, 3f, Color.BLACK)
        }
        private var background: Bitmap? = loadBackground()
        private var current = WordRepository.rotating(this@LockScreenWallpaperService)
        private var visibleNow = false
        override fun onVisibilityChanged(visible: Boolean) {
            val justBecameVisible = visible && !visibleNow
            visibleNow = visible
            if (justBecameVisible) chooseNextWord()
            if (visible) drawFrame()
        }

        override fun onSurfaceChanged(holder: SurfaceHolder, format: Int, width: Int, height: Int) {
            super.onSurfaceChanged(holder, format, width, height)
            drawFrame()
        }

        override fun onSurfaceDestroyed(holder: SurfaceHolder) {
            visibleNow = false
            super.onSurfaceDestroyed(holder)
        }

        private fun chooseNextWord() {
            val words = WordRepository.all(this@LockScreenWallpaperService)
            if (words.isEmpty()) return
            val previous = prefs.getInt("last_word_id", -1)
            val candidates = words.filter { it.id != previous }
            current = candidates[Random.nextInt(candidates.size.coerceAtLeast(1))]
            prefs.edit().putInt("last_word_id", current.id).apply()
            WordRepository.recordShown(this@LockScreenWallpaperService, current, "lock_screen")
        }

        private fun loadBackground(): Bitmap? {
            val file = File(filesDir, BACKGROUND_FILE)
            return if (file.exists()) BitmapFactory.decodeFile(file.absolutePath) else null
        }

        private fun romanize(text: String): String {
            val initials = arrayOf("g", "kk", "n", "d", "tt", "r", "m", "b", "pp", "s", "ss", "", "j", "jj", "ch", "k", "t", "p", "h")
            val vowels = arrayOf("a", "ae", "ya", "yae", "eo", "e", "yeo", "ye", "o", "wa", "wae", "oe", "yo", "u", "wo", "we", "wi", "yu", "eu", "ui", "i")
            val finals = arrayOf("", "k", "k", "ks", "n", "nj", "nh", "t", "l", "lk", "lm", "lb", "ls", "lt", "lp", "lh", "m", "p", "ps", "t", "t", "ng", "t", "t", "k", "t", "p", "t")
            return buildString {
                text.forEach { ch ->
                    val code = ch.code - 0xAC00
                    if (code !in 0 until 11172) append(ch)
                    else {
                        val initial = code / 588
                        val vowel = (code % 588) / 28
                        val final = code % 28
                        append(initials[initial]); append(vowels[vowel]); append(finals[final])
                    }
                }
            }
        }

        private fun drawFrame() {
            if (!visibleNow) return
            val holder = surfaceHolder
            var canvas: Canvas? = null
            try {
                canvas = holder.lockCanvas()
                if (canvas != null) drawContent(canvas)
            } catch (_: Exception) {
            } finally {
                if (canvas != null) holder.unlockCanvasAndPost(canvas)
            }
        }

        private fun drawContent(canvas: Canvas) {
            val w = canvas.width.toFloat()
            val h = canvas.height.toFloat()
            val bg = background
            if (bg != null && !bg.isRecycled) {
                val scale = maxOf(w / bg.width, h / bg.height)
                val sw = w / scale
                val sh = h / scale
                val src = Rect(((bg.width - sw) / 2).toInt(), ((bg.height - sh) / 2).toInt(), ((bg.width + sw) / 2).toInt(), ((bg.height + sh) / 2).toInt())
                canvas.drawBitmap(bg, src, Rect(0, 0, canvas.width, canvas.height), Paint(Paint.ANTI_ALIAS_FLAG))
            } else {
                canvas.drawColor(Color.rgb(24, 10, 43))
            }
            // Gentle shade keeps the system clock and vocabulary legible over bright photos.
            val shade = Paint().apply { color = 0x33000000 }
            canvas.drawRect(0f, 0f, w, h, shade)

            // Android's own lock screen draws the date and clock above this live wallpaper.
            // We intentionally draw only the vocabulary card so the system clock is never duplicated.
            paint.textAlign = Paint.Align.LEFT
            paint.typeface = Typeface.create("sans-serif", Typeface.BOLD)
            paint.textSize = minOf(w * .105f, 76f)
            val left = w * .13f
            val wordY = h * .445f
            canvas.drawText(current.korean, left, wordY, paint)
            paint.textAlign = Paint.Align.LEFT
            paint.typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
            paint.textSize = w * .033f
            canvas.drawText(romanize(current.korean), left, wordY + w * .048f, paint)
            paint.textSize = w * .038f
            canvas.drawText(current.english, left, wordY + w * .095f, paint)
            paint.alpha = 255
            paint.textAlign = Paint.Align.CENTER
        }

        override fun onDestroy() {
            background?.recycle()
            background = null
            super.onDestroy()
        }
    }

    companion object {
        const val BACKGROUND_FILE = "lockscreen_background.jpg"
    }
}
