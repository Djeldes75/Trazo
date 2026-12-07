package io.github.djeldes75.trazo

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.util.AttributeSet
import androidx.appcompat.widget.AppCompatEditText
import androidx.core.content.ContextCompat

/**
 * Caja de texto que parece una hoja de cuaderno: cada línea de texto va sobre
 * su renglón y hay una línea de margen a la izquierda. Los renglones siguen al
 * tamaño de la letra y se mueven junto con el texto al desplazarte.
 */
class LinedEditText @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
) : AppCompatEditText(context, attrs) {

    private val density = resources.displayMetrics.density
    private val rulePaint = Paint().apply {
        color = ContextCompat.getColor(context, R.color.rule)
        strokeWidth = 1f * density
    }
    private val marginPaint = Paint().apply {
        color = ContextCompat.getColor(context, R.color.margin_line)
        strokeWidth = 1.2f * density
    }

    /** Dónde va la línea del margen (el texto empieza un poco después). */
    var marginX = 44f * density

    override fun onDraw(canvas: Canvas) {
        // El lienzo ya viene movido según el desplazamiento, así que los renglones acompañan al texto.
        val step = lineHeight.toFloat()
        val under = 4f * density                       // el renglón queda justo debajo de la letra
        val bottom = (scrollY + height).toFloat()
        var y: Float
        if (lineCount > 0 && layout != null) {
            for (i in 0 until lineCount) {
                y = (getLineBounds(i, null) + under)
                canvas.drawLine(0f, y, width.toFloat() + scrollX, y, rulePaint)
            }
            y = getLineBounds(lineCount - 1, null) + under + step
        } else {
            y = paddingTop + step
        }
        // renglones vacíos hasta el final de la hoja
        while (y < bottom) {
            canvas.drawLine(0f, y, width.toFloat() + scrollX, y, rulePaint)
            y += step
        }
        canvas.drawLine(marginX, scrollY.toFloat(), marginX, bottom, marginPaint)
        super.onDraw(canvas)
    }
}
