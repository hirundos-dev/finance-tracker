package com.example.marle.feature.overview.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.marle.core.designsystem.theme.FinanceTheme
import com.example.marle.core.designsystem.theme.FinanceTypography
import com.example.marle.core.ui.components.Avatar
import com.example.marle.core.ui.R as CoreUiR

/**
 * Верхняя панель главного экрана (Figma `navBar`, `7087:37739`).
 *
 * Слева аватар 40, по центру заголовок, справа иконка уведомлений 24.
 * Тач-таргеты 48×48; статус-бар добавляется к высоте 48.
 */
@Composable
fun OverviewTopBar(
    title: String,
    onProfileClick: () -> Unit,
    onNotificationsClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = FinanceTheme.colors
    Box(
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.statusBars)
            .height(48.dp)
            .padding(horizontal = 8.dp)
    ) {
        Box(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .size(48.dp)
                .clickable(role = Role.Button, onClick = onProfileClick),
            contentAlignment = Alignment.Center
        ) {
            Avatar(
                size = 40,
                backgroundColor = colors.neutralMuted,
                textColor = colors.textDefault
            )
        }

        Text(
            text = title,
            style = FinanceTypography.h5,
            color = colors.textDefault,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .align(Alignment.Center)
                .fillMaxWidth()
                .padding(horizontal = 56.dp)
        )

        Box(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .size(48.dp)
                .clickable(role = Role.Button, onClick = onNotificationsClick),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.Notifications,
                contentDescription = stringResource(CoreUiR.string.settings_notifications),
                tint = colors.textDefault,
                modifier = Modifier.size(24.dp)
            )
        }
    }
}
