package com.example.financetrackercompose.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.financetrackercompose.R
import com.example.financetrackercompose.ui.theme.FinanceTrackerTheme

enum class AppImageSize(val dp: Dp) {
    SMALL(80.dp),
    MEDIUM(120.dp),
    LARGE(160.dp)
}

@Composable
fun AppImage(
    painter: Painter,
    contentDescription: String? = null,
    modifier: Modifier = Modifier,
    size: AppImageSize = AppImageSize.MEDIUM
) {
    Image(
        painter = painter,
        contentDescription = contentDescription,
        modifier = modifier.size(size.dp)
    )
}

@Preview
@Composable
private fun AppImagePreview_Sizes() {
    FinanceTrackerTheme {
        val painter = painterResource(R.drawable.empty_state)
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            AppImage(painter = painter, size = AppImageSize.SMALL)
            Text("SMALL")
            AppImage(painter = painter, size = AppImageSize.MEDIUM)
            Text("MEDIUM")
            AppImage(painter = painter, size = AppImageSize.LARGE)
            Text("LARGE")
        }
    }
}
