package com.example.marle.core.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.marle.core.designsystem.theme.FigmaShadowStyle
import com.example.marle.core.designsystem.theme.FinanceTheme
import com.example.marle.core.designsystem.theme.MarleTheme
import com.example.marle.core.designsystem.theme.figmaShadow
import com.example.marle.core.designsystem.tokens.Spacing
import com.example.marle.core.ui.R as CoreUiR

private val AddButtonSize = 48.dp

/**
 * Плавающая кнопка добавления операции — единственный элемент нижней панели
 * главного экрана (таббара больше нет, backlog 5.5).
 *
 * Ставится в слот `bottomBar` `Scaffold`, поэтому не перекрывает контент:
 * `Scaffold` резервирует высоту, а `navigationBarsPadding()` держит кнопку
 * над системной полосой и на жестовой (24 dp), и на трёхкнопочной навигации.
 */
@Composable
fun FloatingAddButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = FinanceTheme.colors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(end = Spacing.md, top = Spacing.sm, bottom = Spacing.xs),
        horizontalArrangement = Arrangement.End,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(AddButtonSize)
                .figmaShadow(shape = RoundedCornerShape(50), style = FigmaShadowStyle.SHADOW_2)
                .clip(CircleShape)
                .background(colors.brandDefault)
                .clickable(role = Role.Button, onClick = onClick),
            contentAlignment = Alignment.Center
        ) {
            AppIcon24(
                imageVector = Icons.Rounded.Add,
                contentDescription = stringResource(CoreUiR.string.add),
                tint = colors.brandOnDefault
            )
        }
    }
}

@Preview
@Composable
private fun FloatingAddButtonPreviewLight() {
    MarleTheme {
        Box(modifier = Modifier.width(360.dp)) {
            FloatingAddButton(onClick = {})
        }
    }
}

@Preview
@Composable
private fun FloatingAddButtonPreviewDark() {
    MarleTheme(darkTheme = true) {
        Box(modifier = Modifier.width(360.dp)) {
            FloatingAddButton(onClick = {})
        }
    }
}
