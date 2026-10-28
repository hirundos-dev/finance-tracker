package com.example.marle.core.ui

/** Ширина стопки кружков с нахлёстом: n кружков перекрываются на overlapPx каждый. */
fun bankStackWidthPx(count: Int, avatarPx: Int, overlapPx: Int): Int =
    if (count <= 0) 0 else avatarPx + (count - 1) * (avatarPx - overlapPx)

/** Сколько банков не поместилось в стопку (для бейджа «+N»). */
fun avatarOverflowCount(total: Int, max: Int): Int = (total - max).coerceAtLeast(0)

/**
 * Раскладка ряда кружков с бейджем «+N»: сколько кружков показать и сколько
 * осталось за бейджем. [maxSlots] — сколько влезает вместе с бейджем.
 * Если всё влезает без бейджа, показываем все; иначе один слот отдаём бейджу.
 */
data class AvatarRowLayout(val visible: Int, val overflow: Int)

fun buildAvatarRowLayout(total: Int, maxSlots: Int): AvatarRowLayout {
    if (total <= maxSlots) return AvatarRowLayout(visible = total, overflow = 0)
    val visible = (maxSlots - 1).coerceAtLeast(0)
    return AvatarRowLayout(visible = visible, overflow = total - visible)
}