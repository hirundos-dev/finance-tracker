package com.example.marle.core.ui.components

import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import coil3.compose.AsyncImage
import com.example.marle.core.designsystem.tokens.Radius
import java.io.File

/**
 * Coil-модель для относительного пути из `VisualStore`.
 * `null` — фото нет, рисовать иконку.
 */
@Composable
fun rememberVisualImageModel(imagePath: String?): Any? {
    if (imagePath.isNullOrEmpty()) return null
    val context = LocalContext.current
    return remember(imagePath, context) { File(context.filesDir, imagePath) }
}

/** Coil-модель для `content://` URI, выбранного в пикере до сохранения. */
@Composable
fun rememberPickedImageModel(uri: String?): Any? {
    if (uri.isNullOrEmpty()) return null
    return remember(uri) { Uri.parse(uri) }
}

/**
 * Единая точка отрисовки оформления: фото, иначе локальный логотип, иначе
 * иконка на цветном фоне. Используется в формах и списках, чтобы фото, логотип
 * и иконка не рисовались по-разному.
 */
@Composable
fun EntityAvatar(
    imageModel: Any?,
    icon: ImageVector?,
    background: Color,
    size: Dp,
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(Radius.lg),
    tint: Color = Color.White,
    contentDescription: String? = null,
    /** Локальный логотип предустановки; используется, если фото не задано. */
    imageRes: Int? = null
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(background),
        contentAlignment = Alignment.Center
    ) {
        when {
            imageModel != null -> AsyncImage(
                model = imageModel,
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            imageRes != null -> Image(
                painter = painterResource(id = imageRes),
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            icon != null -> Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = tint,
                modifier = Modifier.size(size * 0.5f)
            )
        }
    }
}
