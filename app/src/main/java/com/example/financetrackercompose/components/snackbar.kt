package com.example.financetrackercompose.components


import androidx.compose.animation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.example.financetrackercompose.ui.theme.FinanceTheme
import androidx.compose.ui.unit.dp
import com.example.financetrackercompose.ui.theme.FinanceTypography
import com.example.financetrackercompose.utils.SnackbarManager
import com.example.financetrackercompose.utils.SnackbarType
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest

@Composable
fun AppSnackbarHost(
    modifier: Modifier = Modifier
) {
    var currentMessage by remember { mutableStateOf<String?>(null) }
    var currentType by remember { mutableStateOf(SnackbarType.INFO) }
    var isVisible by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        SnackbarManager.messages.collectLatest { message ->
            currentMessage = message.message
            currentType = message.type
            isVisible = true
            delay(2000)
            isVisible = false
        }
    }

    // Получаем цвет прямо здесь, используя when
    val containerColor = when (currentType) {
        SnackbarType.SUCCESS -> FinanceTheme.colors.successDefault
        SnackbarType.ERROR -> FinanceTheme.colors.errorDefault
        SnackbarType.WARNING -> FinanceTheme.colors.warningDefault
        SnackbarType.INFO -> FinanceTheme.colors.infoDefault
    }

    val icon = when (currentType) {
        SnackbarType.SUCCESS -> Icons.Default.CheckCircle
        SnackbarType.ERROR -> Icons.Default.Error
        SnackbarType.WARNING -> Icons.Default.Warning
        SnackbarType.INFO -> null
    }

    AnimatedVisibility(
        visible = isVisible,
        enter = slideInVertically(initialOffsetY = { -it }) + fadeIn(),
        exit = slideOutVertically(targetOffsetY = { -it }) + fadeOut(),
        modifier = modifier
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            colors = CardDefaults.cardColors(
                containerColor = containerColor
            ),
            shape = androidx.compose.foundation.shape.RoundedCornerShape(16.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                icon?.let {
                    Icon(
                        imageVector = it,
                        contentDescription = null,
                        tint = FinanceTheme.colors.textInverted,
                        modifier = Modifier.size(24.dp)
                    )
                }

                Text(
                    text = currentMessage ?: "",
                    color = FinanceTheme.colors.textInverted,
                    style = FinanceTypography.caption,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}