package io.github.djeldes75.trazo

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.View
import androidx.core.content.ContextCompat
import com.google.mlkit.vision.digitalink.recognition.Ink

/**
 * Recuadro donde escribes con el S Pen.
 * Dibuja tus trazos como tinta de verdad (más gruesos cuando aprietas más el lápiz)
 * y, al mismo tiempo, guarda los puntos con su hora para que ML Kit pueda leer tu letra.
 */
class InkView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
) : View(context, attrs) {

    /** Se llama cada vez que terminas un trazo (al levantar el lápiz). */
    var onStrokeEnded: (() -> Unit)? = null

    /** Se llama cuando el recuadro pasa de vacío a con trazos o al revés. */
    var onEmptyChanged: ((Boolean) -> Unit)? = null

    private val density = resources.displayMetrics.density

    // Tinta: grosor base que cambia con la presión del S Pen
    private val baseWidth = 2.6f * density
    private val inkPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = ContextCompat.getColor(context, R.color.pen_ink)
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    private val rulePaint = Paint().apply {
        color = ContextCompat.getColor(context, R.color.rule)
        strokeWidth = 1f * density
    }
    private val marginPaint = Paint().apply {
        color = ContextCompat.getColor(context, R.color.margin_line)
        strokeWidth = 1.2f * density
    }
    private val ruleGap = 64f * density
    private val marginX = 44f * density

    /** Un punto dibujado: posición y grosor (según la presión). */
    private class Dot(val x: Float, val y: Float, val w: Float)

    // Lo que se ve
    private val drawn = mutableListOf<List<Dot>>()
    private var current: MutableList<Dot>? = null

    // Lo que lee ML Kit
    private val strokes = mutableListOf<Ink.Stroke>()
    private var strokeBuilder: Ink.Stroke.Builder? = null

    // Si alguna vez se usó el S Pen, se ignoran los dedos (para que la palma no raye)
    private var penSeen = false

    val isEmpty: Boolean get() = strokes.isEmpty()

    /** Todos los trazos juntos, listos para reconocer. */
    fun buildInk(): Ink {
        val builder = Ink.builder()
        strokes.forEach { builder.addStroke(it) }
        return builder.build()
    }

    fun undo() {
        if (strokes.isEmpty()) return
        strokes.removeAt(strokes.size - 1)
        drawn.removeAt(drawn.size - 1)
        invalidate()
        if (strokes.isEmpty()) onEmptyChanged?.invoke(true)
    }

    fun clear() {
        val wasEmpty = strokes.isEmpty()
        strokes.clear(); drawn.clear(); current = null; strokeBuilder = null
        invalidate()
        if (!wasEmpty) onEmptyChanged?.invoke(true)
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        // hoja de cuaderno: renglones y margen
        var y = ruleGap
        while (y < height) {
            canvas.drawLine(0f, y, width.toFloat(), y, rulePaint)
            y += ruleGap
        }
        canvas.drawLine(marginX, 0f, marginX, height.toFloat(), marginPaint)
        drawn.forEach { drawStroke(canvas, it) }
        current?.let { drawStroke(canvas, it) }
    }

    /** Une los puntos con tramos cuyo grosor sigue la presión: así parece tinta de verdad. */
    private fun drawStroke(canvas: Canvas, dots: List<Dot>) {
        if (dots.isEmpty()) return
        if (dots.size == 1) {
            val d = dots[0]
            inkPaint.strokeWidth = d.w
            canvas.drawPoint(d.x, d.y, inkPaint)
            return
        }
        for (i in 1 until dots.size) {
            val a = dots[i - 1]; val b = dots[i]
            inkPaint.strokeWidth = (a.w + b.w) / 2f
            canvas.drawLine(a.x, a.y, b.x, b.y, inkPaint)
        }
    }

    private fun widthFor(pressure: Float): Float {
        val p = pressure.coerceIn(0f, 1f)
        return baseWidth * (0.55f + 0.9f * p)
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        val tool = event.getToolType(0)
        val isPen = tool == MotionEvent.TOOL_TYPE_STYLUS || tool == MotionEvent.TOOL_TYPE_ERASER
        if (isPen) penSeen = true
        if (penSeen && !isPen) return false          // palma o dedo: no escribe
        // con el dedo no hay presión real: se usa un grosor medio
        fun w(p: Float) = if (isPen) widthFor(p) else widthFor(0.5f)

        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                parent?.requestDisallowInterceptTouchEvent(true)
                val wasEmpty = strokes.isEmpty()
                current = mutableListOf(Dot(event.x, event.y, w(event.pressure)))
                strokeBuilder = Ink.Stroke.builder().apply {
                    addPoint(Ink.Point.create(event.x, event.y, event.eventTime))
                }
                if (wasEmpty) onEmptyChanged?.invoke(false)
            }
            MotionEvent.ACTION_MOVE -> {
                val b = strokeBuilder ?: return true
                val c = current ?: return true
                // los puntos intermedios hacen la letra más suave y más fácil de leer
                for (i in 0 until event.historySize) {
                    val x = event.getHistoricalX(i); val y = event.getHistoricalY(i)
                    b.addPoint(Ink.Point.create(x, y, event.getHistoricalEventTime(i)))
                    c.add(Dot(x, y, w(event.getHistoricalPressure(i))))
                }
                b.addPoint(Ink.Point.create(event.x, event.y, event.eventTime))
                c.add(Dot(event.x, event.y, w(event.pressure)))
            }
            MotionEvent.ACTION_UP -> {
                val b = strokeBuilder ?: return true
                val c = current ?: return true
                b.addPoint(Ink.Point.create(event.x, event.y, event.eventTime))
                c.add(Dot(event.x, event.y, w(event.pressure)))
                drawn.add(c)
                strokes.add(b.build())
                current = null; strokeBuilder = null
                onStrokeEnded?.invoke()
            }
            MotionEvent.ACTION_CANCEL -> {
                current = null; strokeBuilder = null
                if (strokes.isEmpty()) onEmptyChanged?.invoke(true)
            }
        }
        invalidate()
        return true
    }
}
