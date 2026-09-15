package com.example.financetrackercompose.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import kotlin.math.max
import kotlin.math.min

/** Минимальный AA-контраст для мелкого текста (WCAG 1.4.3). */
const val MinTextContrast = 4.5f

/**
 * WCAG 2.x relative luminance contrast ratio между двумя цветами.
 * Значение 1.0 — одинаковые цвета; 21.0 — чёрный/белый.
 */
fun contrastRatio(a: Color, b: Color): Float {
    val la = a.luminance()
    val lb = b.luminance()
    val lighter = max(la, lb)
    val darker = min(la, lb)
    return (lighter + 0.05f) / (darker + 0.05f)
}

/** Альфа-композиция [over] поверх [under] (пременилипленая, результат непрозрачный). */
fun compositeOver(over: Color, under: Color): Color {
    val alpha = over.alpha + under.alpha * (1f - over.alpha)
    if (alpha <= 0f) return under
    return Color(
        red = (over.red * over.alpha + under.red * under.alpha * (1f - over.alpha)) / alpha,
        green = (over.green * over.alpha + under.green * under.alpha * (1f - over.alpha)) / alpha,
        blue = (over.blue * over.alpha + under.blue * under.alpha * (1f - over.alpha)) / alpha,
        alpha = alpha
    )
}

/**
 * Возвращает вариант [text], близкий к оригинальному, но с контрастом не ниже
 * [minContrast] к [background]. При недостаточном контрасте текст смещается к белому
 * (тёмный фон) или к чёрному (светлый фон); бинарный поиск по [lerp] находит
 * минимальное смещение, сохраняющее порог. Если порог недостижим даже крайним
 * смещением, возвращается белый/чёрный.
 */
fun ensureTextContrast(
    text: Color,
    background: Color,
    minContrast: Float = MinTextContrast
): Color {
    if (contrastRatio(text, background) >= minContrast) return text
    val target = if (background.luminance() < 0.5f) Color.White else Color.Black
    if (contrastRatio(target, background) < minContrast) return target
    var low = 0f
    var high = 1f
    repeat(8) {
        val mid = (low + high) / 2f
        val candidate = lerp(text, target, mid)
        if (contrastRatio(candidate, background) >= minContrast) {
            high = mid
        } else {
            low = mid
        }
    }
    return lerp(text, target, high)
}