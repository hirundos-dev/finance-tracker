package com.example.financetrackercompose.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.financetrackercompose.R
import com.example.financetrackercompose.ui.theme.FinanceTheme
import com.example.financetrackercompose.ui.theme.FinanceTrackerTheme
import com.example.financetrackercompose.ui.theme.ensureTextContrast
import java.util.Locale

@Composable
fun Avatar(
    imageRes: Int? = null,
    painter: Painter? = null,
    text: String? = null,
    size: Int = 40,
    backgroundColor: Color = FinanceTheme.colors.neutralMuted,
    textColor: Color = FinanceTheme.colors.brandDefault,
    onClick: (() -> Unit)? = null
) {
    val displayText = remember(text) {
        text?.take(2)?.uppercase(Locale.ROOT) ?: ""
    }

    val effectiveTextColor = ensureTextContrast(textColor, backgroundColor)

    val avatarContent = @Composable {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(CircleShape)
                .background(backgroundColor),
            contentAlignment = Alignment.Center
        ) {
            when {
                imageRes != null -> Image(
                    painter = painterResource(id = imageRes),
                    contentDescription = stringResource(R.string.avatar),
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
                painter != null -> Image(
                    painter = painter,
                    contentDescription = stringResource(R.string.avatar),
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
                text != null && text.isNotBlank() -> Text(
                    text = displayText,
                    color = effectiveTextColor,
                    fontSize = (size / 2.5).sp,
                    fontWeight = FontWeight.Bold
                )
                else -> Icon(
                    imageVector = Icons.Default.Person,
                    contentDescription = stringResource(R.string.avatar),
                    tint = effectiveTextColor,
                    modifier = Modifier.size((size * 0.6).dp)
                )
            }
        }
    }

    if (onClick != null) {
        IconButton(
            onClick = onClick,
            modifier = Modifier.size(maxOf(size, 48).dp)
        ) {
            avatarContent()
        }
    } else {
        Box(modifier = Modifier.size(size.dp)) {
            avatarContent()
        }
    }
}

@Preview
@Composable
private fun AvatarPreview_Text() {
    FinanceTrackerTheme {
        Avatar(text = "AB")
    }
}

@Preview
@Composable
private fun AvatarPreview_Default() {
    FinanceTrackerTheme {
        Avatar()
    }
}
