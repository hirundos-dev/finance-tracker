package com.example.marle.core.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Person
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
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.marle.core.ui.R
import com.example.marle.core.designsystem.theme.FinanceTheme
import com.example.marle.core.designsystem.theme.FinanceTypography
import com.example.marle.core.designsystem.theme.MarleTheme
import com.example.marle.core.designsystem.theme.ensureTextContrast
import java.util.Locale
import com.example.marle.core.ui.components.AppIcon24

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
                    style = when {
                        size >= 48 -> FinanceTypography.h4
                        size >= 36 -> FinanceTypography.h5
                        size >= 28 -> FinanceTypography.h6
                        else -> FinanceTypography.caption
                    }
                )
                else -> AppIcon24(
                    imageVector = Icons.Rounded.Person,
                    contentDescription = stringResource(R.string.avatar),
                    tint = effectiveTextColor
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
    MarleTheme {
        Avatar(text = "AB")
    }
}

@Preview
@Composable
private fun AvatarPreview_Default() {
    MarleTheme {
        Avatar()
    }
}
