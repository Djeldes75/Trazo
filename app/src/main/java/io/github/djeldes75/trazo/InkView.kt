package io.github.djeldes75.trazo

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.View
import androidx.core.content.ContextCompat
import com.google.mlkit.vision.digitalink.recognition.Ink

/**
 * Recuadro donde escribes con el S Pen.
 * Dibuja tus trazos en pantalla y, al mismo tiempo, guarda los puntos
 * (con su hora) para que ML Kit pueda leer tu letra.
 */
class InkView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
) : View(context, attrs) {

    /** Se llama cada vez que terminas un trazo (al levantar el lápiz). */
    var onStrokeEnded: (() -> Unit)? = null

    /** Se llama cuando el recuadro pasa de vacío a con trazos o al revés. */
    var onEmptyChanged: ((Boolean) -> Unit)? = null

    private val inkPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = ContextCompat.getColor(context, R.color.ink)
        style = Paint.Style.STROKE
        strokeWidth = 3.2f * resources.displayMetrics.density
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    private val rulePaint = Paint().apply {
        color = ContextCompat.getColor(context, R.color.rule)
        strokeWidth = 1f * resources.displayMetrics.density
    }
    private val ruleGap = 64f * resources.displayMetrics.density

    // Lo que se ve
    private val paths = mutableListOf<Path>()
    private var currentPath: Path? = null
    private var lastX = 0f
    private var lastY = 0f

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
        paths.removeAt(paths.size - 1)
        invalidate()
        if (strokes.isEmpty()) onEmptyChanged?.invoke(true)
    }

    fun clear() {
        val wasEmpty = strokes.isEmpty()
        strokes.clear(); paths.clear(); currentPath = null; strokeBuilder = null
        invalidate()
        if (!wasEmpty) onEmptyChanged?.invoke(true)
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        // renglones suaves de guía
        var y = ruleGap
        while (y < height) {
            canvas.drawLine(0f, y, width.toFloat(), y, rulePaint)
            y += ruleGap
        }
        paths.forEach { canvas.drawPath(it, inkPaint) }
        currentPath?.let { canvas.drawPath(it, inkPaint) }
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        val tool = event.getToolType(0)
        val isPen = tool == MotionEvent.TOOL_TYPE_STYLUS || tool == MotionEvent.TOOL_TYPE_ERASER
        if (isPen) penSeen = true
        if (penSeen && !isPen) return false          // palma o dedo: no escribe

        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                parent?.requestDisallowInterceptTouchEvent(true)
                val wasEmpty = strokes.isEmpty()
                val p = Path().apply { moveTo(event.x, event.y) }
                currentPath = p
                lastX = event.x; lastY = event.y
                strokeBuilder = Ink.Stroke.builder().apply {
                    addPoint(Ink.Point.create(event.x, event.y, event.eventTime))
                }
                if (wasEmpty) onEmptyChanged?.invoke(false)
            }
            MotionEvent.ACTION_MOVE -> {
                val b = strokeBuilder ?: return true
                // los puntos intermedios hacen la letra más suave y más fácil de leer
                for (i in 0 until event.historySize) {
                    addPoint(b, event.getHistoricalX(i), event.getHistoricalY(i), event.getHistoricalEventTime(i))
                }
                addPoint(b, event.x, event.y, event.eventTime)
            }
            MotionEvent.ACTION_UP -> {
                val b = strokeBuilder ?: return true
                addPoint(b, event.x, event.y, event.eventTime)
                currentPath?.lineTo(event.x, event.y)
                currentPath?.let { paths.add(it) }
                strokes.add(b.build())
                currentPath = null; strokeBuilder = null
                onStrokeEnded?.invoke()
            }
            MotionEvent.ACTION_CANCEL -> {
                currentPath = null; strokeBuilder = null
                if (strokes.isEmpty()) onEmptyChanged?.invoke(true)
            }
        }
        invalidate()
        return true
    }

    private fun addPoint(b: Ink.Stroke.Builder, x: Float, y: Float, t: Long) {
        b.addPoint(Ink.Point.create(x, y, t))
        // curva suave entre el punto anterior y el nuevo
        currentPath?.quadTo(lastX, lastY, (lastX + x) / 2f, (lastY + y) / 2f)
        lastX = x; lastY = y
    }
}
