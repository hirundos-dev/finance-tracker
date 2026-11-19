package com.example.marle.core.ui.components.crop

private const val MIN_CROP_SIDE = 512f

/** Начальный квадрат — максимальный вписанный в изображение и центрированный. */
fun initialCropRect(width: Int, height: Int): CropRect {
    val side = minOf(width, height).toFloat()
    return CropRect(
        left = (width - side) / 2f,
        top = (height - side) / 2f,
        side = side,
    )
}

/** Ограничивает квадрат изображением, сохраняя левый/верхний край где возможно. */
fun clampCropRect(rect: CropRect, width: Int, height: Int): CropRect {
    val shortSide = minOf(width, height).toFloat()
    val side = rect.side.coerceIn(minOf(MIN_CROP_SIDE, shortSide), shortSide)
    return CropRect(
        left = rect.left.coerceIn(0f, maxOf(0f, width - side)),
        top = rect.top.coerceIn(0f, maxOf(0f, height - side)),
        side = side,
    )
}

/** Сдвиг на экранные дельты с поправкой на масштаб просмотра. */
fun panCropRect(
    rect: CropRect,
    dx: Float,
    dy: Float,
    scale: Float,
    width: Int,
    height: Int,
): CropRect {
    if (!scale.isFinite() || scale <= 0f) return clampCropRect(rect, width, height)
    return clampCropRect(
        rect.copy(
            left = rect.left - dx / scale,
            top = rect.top - dy / scale,
        ),
        width,
        height,
    )
}

/** Масштабирование вокруг центра квадрата; при некорректном факторе — без изменений. */
fun zoomCropRect(rect: CropRect, factor: Float, width: Int, height: Int): CropRect {
    if (!factor.isFinite() || factor <= 0f) return rect
    val centerX = rect.left + rect.side / 2f
    val centerY = rect.top + rect.side / 2f
    val shortSide = minOf(width, height).toFloat()
    val side = (rect.side / factor).coerceIn(minOf(MIN_CROP_SIDE, shortSide), shortSide)
    return clampCropRect(
        CropRect(
            left = centerX - side / 2f,
            top = centerY - side / 2f,
            side = side,
        ),
        width,
        height,
    )
}

/** Масштаб просмотра: сколько пикселей экрана приходится на единицу стороны квадрата. */
fun viewScale(rect: CropRect, viewSide: Float): Float =
    if (rect.side > 0f && viewSide.isFinite()) viewSide / rect.side else 0f
