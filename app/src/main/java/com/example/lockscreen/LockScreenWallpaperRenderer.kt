package com.example.lockscreen

import android.app.WallpaperManager
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.os.Build
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import android.util.DisplayMetrics
import android.view.WindowManager

/**
 * Renders a crisp, clean, zero-clutter Bitmap displaying ONLY:
 *   - English Word / Sentence Pattern
 *   - IPA Pronunciation
 *   - Vietnamese Meaning
 * and applies it directly to the device's LOCK SCREEN WALLPAPER (WallpaperManager.FLAG_LOCK).
 *
 * Home screen wallpaper (FLAG_SYSTEM) is NEVER modified.
 * Zero popups, zero overlay permissions, zero taps required — visible at 0ms when screen wakes!
 */
object LockScreenWallpaperRenderer {

    private fun getScreenDimensions(context: Context): Pair<Int, Int> {
        return try {
            val wm = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
            val dm = DisplayMetrics()
            @Suppress("DEPRECATION")
            wm.defaultDisplay.getRealMetrics(dm)
            val w = dm.widthPixels.coerceIn(720, 1440)
            val h = dm.heightPixels.coerceIn(1280, 3200)
            Pair(w, h)
        } catch (_: Exception) {
            val dm = context.resources.displayMetrics
            val w = dm.widthPixels.coerceIn(720, 1440)
            val h = dm.heightPixels.coerceIn(1280, 3200)
            Pair(w, h)
        }
    }

    private fun buildLayout(
        text: String,
        paint: TextPaint,
        maxWidth: Int
    ): StaticLayout {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            StaticLayout.Builder.obtain(text, 0, text.length, paint, maxWidth.coerceAtLeast(100))
                .setAlignment(Layout.Alignment.ALIGN_CENTER)
                .setLineSpacing(4f, 1.15f)
                .setIncludePad(false)
                .build()
        } else {
            @Suppress("DEPRECATION")
            StaticLayout(text, paint, maxWidth.coerceAtLeast(100), Layout.Alignment.ALIGN_CENTER, 1.15f, 4f, false)
        }
    }

    private fun createBitmap(
        width: Int,
        height: Int,
        word: LockScreenWordItem?,
        sentence: LockScreenSentenceItem?
    ): Bitmap {
        val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val scale = width / 1080f

        // 1. Sleek atmospheric dark-blue gradient background (matches native lock-screen aesthetics)
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, width * 0.25f, height.toFloat(),
                intArrayOf(
                    Color.parseColor("#061224"),
                    Color.parseColor("#0B203B"),
                    Color.parseColor("#133158"),
                    Color.parseColor("#08172B")
                ),
                floatArrayOf(0f, 0.32f, 0.68f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bgPaint)

        // Subtle soft radial glow behind the reading area (pure ambient depth, NOT a popup box!)
        val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = android.graphics.RadialGradient(
                width / 2f,
                height * 0.54f,
                width * 0.72f,
                Color.parseColor("#2A3B82F6"),
                Color.TRANSPARENT,
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), glowPaint)

        val sidePad = (84f * scale).toInt()
        val maxTextW = (width - sidePad * 2).coerceAtLeast(300)
        val bothShown = (word != null && sentence != null)

        // Paints
        val labelPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER
            textSize = 26f * scale
            letterSpacing = 0.22f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }

        val wordPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = (if (bothShown) 82f else 98f) * scale
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            setShadowLayer(12f * scale, 0f, 4f * scale, Color.parseColor("#55000000"))
        }

        val wordIpaPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#C4B5FD")
            textSize = (if (bothShown) 40f else 46f) * scale
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.ITALIC)
        }

        val wordMeaningPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#FDE68A")
            textSize = (if (bothShown) 48f else 56f) * scale
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }

        val sentPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = (if (bothShown) 58f else 68f) * scale
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            setShadowLayer(10f * scale, 0f, 4f * scale, Color.parseColor("#55000000"))
        }

        val sentIpaPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#7DD3FC")
            textSize = (if (bothShown) 35f else 40f) * scale
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.ITALIC)
        }

        val sentMeaningPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#FDE68A")
            textSize = (if (bothShown) 44f else 50f) * scale
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }

        // Measure total content height dynamically so it centers perfectly between system clock & fingerprint area
        val gapLabelToMain = 22f * scale
        val gapMainToIpa = 18f * scale
        val gapIpaToMeaning = 22f * scale
        val dividerBlockH = 88f * scale

        // Pre-build layouts (shrink main font slightly if extremely long)
        var wLayout: StaticLayout? = null
        var wIpaLayout: StaticLayout? = null
        var wMeaningLayout: StaticLayout? = null
        var totalH = 0f

        if (word != null) {
            if (word.word.length > 18) wordPaint.textSize *= 0.80f
            wLayout = buildLayout(word.word, wordPaint, maxTextW)
            wIpaLayout = if (word.pronunciation.isNotBlank()) buildLayout(word.pronunciation, wordIpaPaint, maxTextW) else null
            wMeaningLayout = buildLayout(word.meaning, wordMeaningPaint, maxTextW)

            totalH += (34f * scale) + gapLabelToMain + wLayout.height
            if (wIpaLayout != null) totalH += gapMainToIpa + wIpaLayout.height
            totalH += gapIpaToMeaning + wMeaningLayout.height
        }

        if (bothShown) totalH += dividerBlockH

        var sLayout: StaticLayout? = null
        var sIpaLayout: StaticLayout? = null
        var sMeaningLayout: StaticLayout? = null

        if (sentence != null) {
            if (sentence.structure.length > 52) sentPaint.textSize *= 0.82f
            sLayout = buildLayout(sentence.structure, sentPaint, maxTextW)
            sIpaLayout = if (sentence.pronunciation.isNotBlank()) buildLayout(sentence.pronunciation, sentIpaPaint, maxTextW) else null
            sMeaningLayout = buildLayout(sentence.meaning, sentMeaningPaint, maxTextW)

            totalH += (34f * scale) + gapLabelToMain + sLayout.height
            if (sIpaLayout != null) totalH += gapMainToIpa + sIpaLayout.height
            totalH += gapIpaToMeaning + sMeaningLayout.height
        }

        // Safe zone: below native lock-screen clock (~29% of height) and above fingerprint/shortcuts (~79% of height)
        val safeTop = height * 0.30f
        val safeBottom = height * 0.78f
        val safeCenter = (safeTop + safeBottom) / 2f
        var curY = (safeCenter - totalH / 2f).coerceAtLeast(safeTop)

        fun drawStaticLayout(layout: StaticLayout, y: Float) {
            canvas.save()
            canvas.translate(sidePad.toFloat(), y)
            layout.draw(canvas)
            canvas.restore()
        }

        // Draw Word Block
        if (word != null && wLayout != null && wMeaningLayout != null) {
            labelPaint.color = Color.parseColor("#7DD3FC")
            canvas.drawText("TỪ VỰNG", width / 2f, curY + 26f * scale, labelPaint)
            curY += 34f * scale + gapLabelToMain

            drawStaticLayout(wLayout, curY)
            curY += wLayout.height

            if (wIpaLayout != null) {
                curY += gapMainToIpa
                drawStaticLayout(wIpaLayout, curY)
                curY += wIpaLayout.height
            }

            curY += gapIpaToMeaning
            drawStaticLayout(wMeaningLayout, curY)
            curY += wMeaningLayout.height
        }

        // Delicate Divider if both shown
        if (bothShown) {
            val midY = curY + dividerBlockH / 2f
            val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#44FFFFFF")
                strokeWidth = 2f * scale
            }
            val lineW = 140f * scale
            canvas.drawLine(width / 2f - lineW / 2f, midY, width / 2f + lineW / 2f, midY, linePaint)
            curY += dividerBlockH
        }

        // Draw Sentence Pattern Block
        if (sentence != null && sLayout != null && sMeaningLayout != null) {
            labelPaint.color = Color.parseColor("#D8B4FE")
            canvas.drawText("MẪU CÂU", width / 2f, curY + 26f * scale, labelPaint)
            curY += 34f * scale + gapLabelToMain

            drawStaticLayout(sLayout, curY)
            curY += sLayout.height

            if (sIpaLayout != null) {
                curY += gapMainToIpa
                drawStaticLayout(sIpaLayout, curY)
                curY += sIpaLayout.height
            }

            curY += gapIpaToMeaning
            drawStaticLayout(sMeaningLayout, curY)
        }

        // Tiny subtle brand watermark near bottom (above home swipe bar)
        val wmPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER
            color = Color.parseColor("#55FFFFFF")
            textSize = 24f * scale
            letterSpacing = 0.14f
        }
        canvas.drawText("BQ VOCAPLAY", width / 2f, height * 0.86f, wmPaint)

        return bmp
    }

    /**
     * Generates and sets the device's LOCK SCREEN wallpaper (FLAG_LOCK only).
     * Returns Result.success(summary) or Result.failure(error).
     */
    fun applyLockScreenWallpaper(
        context: Context,
        word: LockScreenWordItem?,
        sentence: LockScreenSentenceItem?
    ): Result<String> {
        if (word == null && sentence == null) {
            return Result.failure(IllegalArgumentException("Không có từ vựng hoặc mẫu câu để hiển thị."))
        }
        return try {
            val (w, h) = getScreenDimensions(context)
            val bmp = createBitmap(w, h, word, sentence)
            val wm = WallpaperManager.getInstance(context)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                wm.setBitmap(bmp, null, false, WallpaperManager.FLAG_LOCK)
            } else {
                wm.setBitmap(bmp)
            }
            bmp.recycle()

            val summary = buildString {
                if (word != null) append("Từ: ${word.word}")
                if (word != null && sentence != null) append(" • ")
                if (sentence != null) append("Câu: ${sentence.structure}")
            }
            Result.success(summary)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Clears the custom lock-screen wallpaper so Android restores the system default (linked to Home wallpaper).
     */
    fun clearLockScreenWallpaper(context: Context): Result<Unit> {
        return try {
            val wm = WallpaperManager.getInstance(context)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                wm.clear(WallpaperManager.FLAG_LOCK)
            }
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
