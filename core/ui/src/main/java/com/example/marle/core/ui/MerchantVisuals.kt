package com.example.marle.core.ui

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.runtime.Stable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.marle.core.ui.components.merchantLogoResOrNull
import com.example.marle.data.Merchant
import com.example.marle.data.MerchantMatcher

/** Оформление мерчанта, подставляемое в строку операции вместо иконки категории. */
@Stable
data class MerchantVisual(
    val icon: ImageVector,
    val background: Color,
    val imagePath: String,
    /** Логотип предустановки по `presetKey`; `null` у пользовательских мерчантов. */
    val logoRes: Int? = null
)

/**
 * Индекс оформления мерчантов: сопоставитель и готовые визуалы создаются один раз
 * на переданный список, чтобы не пересчитываться при показе каждой операции.
 */
class MerchantVisuals(merchants: List<Merchant>) {
    private val matcher = MerchantMatcher(merchants)
    private val visuals: Map<Long, MerchantVisual> = merchants.associate { m ->
        m.id to MerchantVisual(
            icon = availableIconsByName[m.iconName]?.icon ?: Icons.Rounded.ShoppingCart,
            background = availableColors.getOrElse(m.colorIndex) { availableColors[0] },
            imagePath = m.imagePath,
            logoRes = merchantLogoResOrNull(m.presetKey)
        )
    }

    fun visualFor(note: String): MerchantVisual? = matcher.match(note)?.let { visuals[it.id] }
}
