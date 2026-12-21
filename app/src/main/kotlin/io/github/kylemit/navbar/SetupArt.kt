package io.github.kylemit.navbar

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.util.AttributeSet
import android.view.View
import kotlin.math.min
import kotlin.math.sin

/** The lower half of a phone, showing whether the button strip is present. Drawn in dp. */
internal class PhoneArtView(context: Context, attrs: AttributeSet?) : View(context, attrs) {
    enum class Strip { SHOWN, MISSING, FADED }

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val screen = Path().apply {
        addRoundRect(RectF(12f, -40f, 252f, 224f), 24f, 24f, Path.Direction.CW)
    }
    private val waves = WAVES.map { wave ->
        wave.color to Path().apply {
            moveTo(12f, 224f)
            for (i in 0..40) lineTo(12f + 6 * i, wave.y + wave.height * sin(wave.phase + i * 0.155f))
            lineTo(252f, 224f)
            close()
        }
    }
    private val icons = NavigationAction.entries.map { context.getDrawable(it.icon)!!.mutate() }

    var strip = Strip.MISSING
        set(value) { field = value; invalidate() }
    var tint = Color.WHITE
        set(value) { field = value; invalidate() }
    /** Height of the status bar, which the phone fades out beneath. */
    var topInset = 0
        set(value) { field = value; requestLayout() }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val height = (HEIGHT_DP * resources.displayMetrics.density).toInt() + topInset
        setMeasuredDimension(MeasureSpec.getSize(widthMeasureSpec), height)
    }

    override fun onDraw(canvas: Canvas) {
        val dp = resources.displayMetrics.density
        canvas.drawColor(tint)
        canvas.save()
        canvas.translate((width - 264 * dp) / 2, height - 252 * dp)
        canvas.scale(dp, dp)
        fill(BEZEL)
        canvas.drawRoundRect(2f, -40f, 262f, 234f, 34f, 34f, paint)
        canvas.save()
        canvas.clipPath(screen)
        canvas.drawColor(0xFFFFF3E4.toInt())
        fill(0xFFFFCF70.toInt())
        canvas.drawCircle(186f, 62f, 26f, paint)
        waves.forEach { (color, path) -> fill(color); canvas.drawPath(path, paint) }
        drawStrip(canvas)
        canvas.restore()
        canvas.restore()

        val fadeEnd = topInset + 28 * dp
        paint.shader = LinearGradient(
            0f, 0f, 0f, fadeEnd, intArrayOf(tint, tint, tint and 0x00FFFFFF),
            floatArrayOf(0f, topInset / fadeEnd, 1f), Shader.TileMode.CLAMP,
        )
        fill(Color.BLACK)
        canvas.drawRect(0f, 0f, width.toFloat(), fadeEnd, paint)
        paint.shader = null
    }

    private fun drawStrip(canvas: Canvas) {
        if (strip == Strip.SHOWN) {
            fill(0xEB0E7C74.toInt())
            canvas.drawRect(12f, 190f, 252f, 224f, paint)
        } else {
            fill(0xC0FFFFFF.toInt())
            canvas.drawRoundRect(26f, 193f, 238f, 219f, 13f, 13f, paint)
            stroke(BEZEL, 1.6f)
            paint.pathEffect = DashPathEffect(floatArrayOf(5f, 5f), 0f)
            canvas.drawRoundRect(26f, 193f, 238f, 219f, 13f, 13f, paint)
            paint.pathEffect = null
        }
        if (strip == Strip.MISSING) return
        icons.zip(NavbarConfig.iconCenters).forEach { (icon, center) ->
            val x = (12 + center * 240 - 8).toInt()
            icon.setBounds(x, 198, x + 16, 214)
            if (strip == Strip.FADED) icon.setTint(0x80474E60.toInt()) else icon.setTintList(null)
            icon.draw(canvas)
        }
    }

    private fun fill(color: Int) {
        paint.style = Paint.Style.FILL
        paint.color = color
    }

    private fun stroke(color: Int, width: Float) {
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = width
        paint.color = color
    }

    private class Wave(val y: Float, val height: Float, val phase: Float, val color: Int)

    private companion object {
        const val HEIGHT_DP = 208
        val BEZEL = 0xFF1F2A44.toInt()
        val WAVES = listOf(
            Wave(84f, 18f, 0f, 0xFFFFB79A.toInt()),
            Wave(106f, 20f, 1.2f, 0xFFF58CA6.toInt()),
            Wave(130f, 18f, 2.5f, 0xFFB58AE6.toInt()),
            Wave(154f, 16f, 3.7f, 0xFF7C8DF0.toInt()),
            Wave(178f, 12f, 5f, 0xFF55B7E8.toInt()),
        )
    }
}

/** Shows progress through setup, then one symbol for the finished, paused or disconnected state. */
internal class BadgeView(context: Context, attrs: AttributeSet?) : View(context, attrs) {
    enum class Mark { STEP, WAIT, CHECK, POWER, ALERT }

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
        typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
        textAlign = Paint.Align.CENTER
        textSize = 19f
    }
    private var mark = Mark.STEP
    private var stepsDone = 0
    private var page = Color.WHITE
    private var color = Color.BLACK
    private var track = Color.LTGRAY

    fun show(mark: Mark, page: Int, color: Int, track: Int, stepsDone: Int = 0) {
        this.mark = mark
        this.page = page
        this.color = color
        this.track = track
        this.stepsDone = stepsDone
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        val scale = min(width, height) / 52f
        canvas.scale(scale, scale)
        circle(canvas, 26f, page)
        if (mark == Mark.STEP || mark == Mark.WAIT) drawRing(canvas) else drawSymbol(canvas)
    }

    private fun drawRing(canvas: Canvas) {
        circle(canvas, 20f, Color.WHITE)
        line(track, 5f)
        canvas.drawCircle(26f, 26f, 20f, paint)
        paint.color = color
        if (mark == Mark.WAIT) {
            paint.style = Paint.Style.FILL
            for (x in listOf(18f, 26f, 34f)) canvas.drawCircle(x, 26f, 2.4f, paint)
            return
        }
        if (stepsDone > 0) canvas.drawArc(6f, 6f, 46f, 46f, -90f, 180f * stepsDone, false, paint)
        paint.style = Paint.Style.FILL
        paint.color = 0xFF1C2233.toInt()
        canvas.drawText("${stepsDone + 1}", 26f, 32.7f, paint)
    }

    private fun drawSymbol(canvas: Canvas) {
        circle(canvas, 22f, color)
        line(Color.WHITE, 2.8f)
        when (mark) {
            Mark.CHECK -> canvas.drawLines(floatArrayOf(18f, 26.5f, 23.5f, 32f, 23.5f, 32f, 34.5f, 20.5f), paint)
            Mark.POWER -> {
                canvas.drawLine(26f, 16.5f, 26f, 25f, paint)
                canvas.drawArc(17f, 18f, 35f, 36f, -48f, 276f, false, paint)
            }
            else -> {
                canvas.drawLine(26f, 17.5f, 26f, 28f, paint)
                canvas.drawPoint(26f, 34f, paint)
            }
        }
    }

    private fun circle(canvas: Canvas, radius: Float, fill: Int) {
        paint.style = Paint.Style.FILL
        paint.color = fill
        canvas.drawCircle(26f, 26f, radius, paint)
    }

    private fun line(stroke: Int, width: Float) {
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = width
        paint.color = stroke
    }
}
