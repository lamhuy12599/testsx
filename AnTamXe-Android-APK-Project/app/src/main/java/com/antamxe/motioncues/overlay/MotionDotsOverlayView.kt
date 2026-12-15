package com.antamxe.motioncues.overlay

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.view.Choreographer
import android.view.View
import com.antamxe.motioncues.model.DotTheme
import com.antamxe.motioncues.model.LayoutMode
import com.antamxe.motioncues.model.MotionConfig
import kotlin.math.roundToInt

class MotionDotsOverlayView(context: Context) : View(context), Choreographer.FrameCallback {

    private var config = MotionConfig()
    private val density = resources.displayMetrics.density

    private var targetNormX = 0f
    private var targetNormY = 0f
    private var renderX = 0f
    private var renderY = 0f

    private val trailHistory = ArrayDeque<Pair<Float, Float>>(6)
    private var isAnimating = false

    private val haloPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }

    private val corePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }

    private val trailPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }

    fun applyConfig(newConfig: MotionConfig) {
        config = newConfig
        invalidate()
    }

    fun updateMotionTarget(normX: Float, normY: Float) {
        targetNormX = normX
        targetNormY = normY
    }

    fun startLoop() {
        if (!isAnimating) {
            isAnimating = true
            Choreographer.getInstance().postFrameCallback(this)
        }
    }

    fun stopLoop() {
        isAnimating = false
        Choreographer.getInstance().removeFrameCallback(this)
    }

    override fun doFrame(frameTimeNanos: Long) {
        if (!isAnimating) return

        // Nội suy mượt ở tần số màn hình 60/120Hz
        renderX += (targetNormX - renderX) * 0.22f
        renderY += (targetNormY - renderY) * 0.22f

        if (config.showTrails) {
            trailHistory.addFirst(renderX to renderY)
            while (trailHistory.size > 5) {
                trailHistory.removeLast()
            }
        } else if (trailHistory.isNotEmpty()) {
            trailHistory.clear()
        }

        invalidate()
        Choreographer.getInstance().postFrameCallback(this)
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 0f || h <= 0f) return

        val radiusPx = (config.dotSizeDp * density) * 0.5f
        val maxShiftPx = 54f * density
        val shiftX = renderX * maxShiftPx
        val shiftY = renderY * maxShiftPx

        val alphaByte = (config.opacity.coerceIn(0.2f, 1f) * 255).roundToInt()

        when (config.dotTheme) {
            DotTheme.ADAPTIVE -> {
                haloPaint.color = Color.argb((alphaByte * 0.48f).roundToInt(), 15, 23, 42)
                corePaint.color = Color.argb(alphaByte, 248, 250, 252)
                trailPaint.color = Color.argb((alphaByte * 0.25f).roundToInt(), 148, 163, 184)
            }
            DotTheme.AMBER -> {
                haloPaint.color = Color.argb((alphaByte * 0.42f).roundToInt(), 28, 25, 23)
                corePaint.color = Color.argb(alphaByte, 251, 191, 36)
                trailPaint.color = Color.argb((alphaByte * 0.25f).roundToInt(), 245, 158, 11)
            }
            DotTheme.SKY -> {
                haloPaint.color = Color.argb((alphaByte * 0.42f).roundToInt(), 15, 23, 42)
                corePaint.color = Color.argb(alphaByte, 96, 165, 250)
                trailPaint.color = Color.argb((alphaByte * 0.25f).roundToInt(), 59, 130, 246)
            }
        }

        val anchors = buildAnchorPoints(w, h)
        val spacingY = h / (config.dotCount.coerceAtLeast(3) + 1)

        for ((baseX, baseY) in anchors) {
            // Quấn vòng mượt theo trục dọc khi xe tăng tốc / phanh liên tục
            val wrappedOffsetY = ((shiftY % spacingY) + spacingY) % spacingY - spacingY * 0.5f
            val finalX = baseX + shiftX
            val finalY = baseY + wrappedOffsetY

            if (config.showTrails) {
                trailHistory.forEachIndexed { idx, (tx, ty) ->
                    val factor = (trailHistory.size - idx).toFloat() / trailHistory.size
                    trailPaint.alpha = (alphaByte * 0.22f * factor).roundToInt()
                    val tWrappedY = (((ty * maxShiftPx) % spacingY) + spacingY) % spacingY - spacingY * 0.5f
                    canvas.drawCircle(baseX + tx * maxShiftPx, baseY + tWrappedY, radiusPx * 0.72f, trailPaint)
                }
            }

            // Viền halo ngoài + chấm lõi bên trong giúp nhìn rõ trên cả app nền sáng lẫn nền tối
            canvas.drawCircle(finalX, finalY, radiusPx * 1.32f, haloPaint)
            canvas.drawCircle(finalX, finalY, radiusPx, corePaint)
        }
    }

    private fun buildAnchorPoints(w: Float, h: Float): List<Pair<Float, Float>> {
        val points = ArrayList<Pair<Float, Float>>()
        val rows = config.dotCount.coerceIn(3, 12)
        val marginX = 22f * density
        val topPad = h * 0.14f
        val bottomPad = h * 0.86f
        val spanY = bottomPad - topPad

        if (config.layoutMode == LayoutMode.EDGES) {
            for (i in 0 until rows) {
                val fraction = if (rows == 1) 0.5f else i.toFloat() / (rows - 1)
                val y = topPad + fraction * spanY
                points.add(marginX to y)
                points.add((w - marginX) to y)
            }
        } else {
            // Lưới 3 cột phân bố ở vùng rìa và giữa thưa để không che chữ khi đọc
            val cols = listOf(marginX, w * 0.5f, w - marginX)
            for (i in 0 until rows) {
                val fraction = if (rows == 1) 0.5f else i.toFloat() / (rows - 1)
                val y = topPad + fraction * spanY
                for ((colIdx, x) in cols.withIndex()) {
                    // Cột giữa chỉ hiển thị xen kẽ để giữ vùng đọc trung tâm thoáng
                    if (colIdx == 1 && i % 2 == 1) continue
                    points.add(x to y)
                }
            }
        }
        return points
    }
}
