package com.example.marle.core.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import com.example.marle.core.designsystem.tokens.Radius
import com.example.marle.data.CashbackCategory
import com.example.marle.core.ui.cashbackCategoryColorsOf
import com.example.marle.core.ui.cashbackCategoryIcon
import com.example.marle.core.ui.cashbackCategoryLogoRes
import com.example.marle.core.ui.bankStackWidthPx
import com.example.marle.core.ui.buildAvatarRowLayout
import kotlin.math.roundToInt

/** Своё фото категории важнее и подставленного, и явного логотипа. */
internal fun resolveCategoryImageRes(
    imagePath: String,
    imageRes: Int?,
    matchedLogoRes: Int?
): Int? = if (imagePath.isNotEmpty()) null else imageRes ?: matchedLogoRes

/**
 * Плашка категории кешбэка: фото, иначе иконка на цветном фоне.
 * Не кнопка — нажимается карточка целиком, поэтому ни ripple, ни тач-таргета здесь нет.
 */
@Composable
fun CategoryAvatar(
    category: CashbackCategory,
    size: Dp,
    modifier: Modifier = Modifier,
    imageRes: Int? = null
) {
    val (background, foreground) = cashbackCategoryColorsOf(category)
    val matchedLogo = if (imageRes == null && category.imagePath.isBlank()) cashbackCategoryLogoRes(category) else null
    val logoRes = resolveCategoryImageRes(category.imagePath, imageRes, matchedLogo)
    CategoryAvatar(
        icon = cashbackCategoryIcon(category),
        background = background,
        foreground = foreground,
        size = size,
        modifier = modifier,
        imageModel = rememberVisualImageModel(category.imagePath),
        imageRes = logoRes
    )
}

/** Ядро плашки: без данных о категории, чтобы переиспользовать в превью и тестах. */
@Composable
fun CategoryAvatar(
    icon: ImageVector,
    background: Color,
    foreground: Color,
    size: Dp,
    modifier: Modifier = Modifier,
    imageModel: Any? = null,
    imageRes: Int? = null
) {
    if (imageModel != null || imageRes != null) {
        EntityAvatar(
            imageModel = imageModel,
            icon = null,
            background = background,
            size = size,
            modifier = modifier,
            shape = RoundedCornerShape(Radius.lg),
            imageRes = imageRes
        )
        return
    }
    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(Radius.lg))
            .background(background),
        contentAlignment = Alignment.Center
    ) {
        // Иконка 24dp внутри плашки 40dp — отступ 8dp, как в макете.
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = foreground,
            modifier = Modifier.size(size * 0.6f)
        )
    }
}

/**
 * Стопка плашек категорий с нахлёстом и бейджем «+N» при переполнении.
 * Нахлёст и ширина считаются так же, как у стопки банков: `n × size − (n−1) × overlap`.
 *
 * [maxSlots] — сколько кружков помещается в ряд **вместе с бейджем**. Если всё
 * влезает без бейджа, показываем все; иначе один слот отдаём бейджу, чтобы
 * ряд не вылез за ширину.
 */
@Composable
fun CategoryAvatarRow(
    categories: List<CashbackCategory>,
    size: Dp,
    overlap: Dp,
    maxSlots: Int,
    modifier: Modifier = Modifier,
) {
    if (categories.isEmpty()) return
    val layout = buildAvatarRowLayout(categories.size, maxSlots)
    val shown = categories.take(layout.visible)
    val overflow = layout.overflow

    val density = LocalDensity.current
    val sizePx = with(density) { size.toPx().roundToInt() }
    val overlapPx = with(density) { overlap.toPx().roundToInt() }
    val stepPx = sizePx - overlapPx
    val widthPx = bankStackWidthPx(shown.size + if (overflow > 0) 1 else 0, sizePx, overlapPx)

    Layout(
        modifier = modifier
            .width(with(density) { widthPx.toDp() })
            .height(size),
        content = {
            shown.forEach { category ->
                CategoryAvatar(category = category, size = size)
            }
            AvatarOverflow(count = overflow, size = size)
        }
    ) { measurables, _ ->
        val placeables = measurables.map { it.measure(Constraints.fixed(sizePx, sizePx)) }
        layout(widthPx, sizePx) {
            for (index in placeables.indices.reversed()) {
                placeables[index].placeRelative(x = index * stepPx, y = 0)
            }
        }
    }
}
