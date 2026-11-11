package com.example.marle.core.ui

import java.io.Serializable

/**
 * Оформление сущности: иконка + цвет или фото.
 *
 * `Serializable`, а не `Parcelable`, чтобы класть результат в `SavedStateHandle`
 * без подключения kotlin-parcelize. [imagePath] — уже сохранённый файл
 * (`VisualStore`), [pickedImageUri] — выбранный в пикере, но ещё не сохранённый
 * `content://`: файл копируется только при сохранении сущности.
 */
data class VisualSelection(
    val iconName: String = "",
    val colorIndex: Int = 0,
    val imagePath: String = "",
    val pickedImageUri: String? = null
) : Serializable

/** Ключ seed/результата пикера в `SavedStateHandle` экранов-владельцев. */
const val VISUAL_SELECTION_KEY = "visual_selection"
