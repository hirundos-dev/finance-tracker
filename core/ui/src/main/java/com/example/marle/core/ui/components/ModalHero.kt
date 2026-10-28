package com.example.marle.core.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.marle.core.designsystem.theme.FinanceTheme
import com.example.marle.core.designsystem.theme.MarleTheme

/**
 * Изображение для слота `heroImage` в [ModalCard].
 *
 * Слот в [ModalCard] — контейнер 120.dp **без** `contentAlignment`, то есть
 * содержимое прижато к левому верхнему углу. Центрирование поэтому задаётся
 * здесь, через `fillMaxSize()`: без него круг уезжает на 24.dp влево и вверх.
 *
 * Цвета по умолчанию — брендовые. Для разрушающих подтверждений имеет смысл
 * передавать `errorSoft`/`errorDefault`.
 */
@Composable
fun ModalHero(
    imageVector: ImageVector,
    modifier: Modifier = Modifier,
    backgroundColor: Color = FinanceTheme.colors.brandSoft,
    tint: Color = FinanceTheme.colors.brandDefault,
    contentDescription: String? = null,
    size: Dp = 72.dp
) {
    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(size)
                .clip(CircleShape)
                .background(backgroundColor),
            contentAlignment = Alignment.Center
        ) {
            AppIcon24(
                imageVector = imageVector,
                contentDescription = contentDescription,
                tint = tint
            )
        }
    }
}

@Preview
@Composable
private fun ModalHeroPreview() {
    MarleTheme {
        ModalHero(imageVector = Icons.Rounded.VisibilityOff)
    }
}