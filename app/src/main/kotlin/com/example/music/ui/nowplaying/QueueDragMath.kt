package com.example.music.ui.nowplaying

import kotlin.math.ceil
import kotlin.math.floor

/**
 * Preview de reorden en la cola. El índice real no cambia hasta soltar.
 * [stridePx] es la distancia entre el tope de una fila y el de la siguiente.
 */
object QueueDragMath {
    fun targetIndex(fromIndex: Int, offsetY: Float, stridePx: Float, lastIndex: Int): Int {
        if (stridePx <= 0f || lastIndex < 0) return fromIndex.coerceAtLeast(0)
        val steps = offsetY / stridePx
        val delta = if (steps >= 0f) floor(steps + 0.5f).toInt() else ceil(steps - 0.5f).toInt()
        return (fromIndex + delta).coerceIn(0, lastIndex)
    }

    /** Desplaza las filas intermedias una posición para abrir el hueco de destino. */
    fun neighborShiftPx(index: Int, fromIndex: Int, targetIndex: Int, stridePx: Float): Float {
        if (index == fromIndex || stridePx == 0f || targetIndex == fromIndex) return 0f
        if (targetIndex > fromIndex && index in (fromIndex + 1)..targetIndex) return -stridePx
        if (targetIndex < fromIndex && index in targetIndex until fromIndex) return stridePx
        return 0f
    }
}
