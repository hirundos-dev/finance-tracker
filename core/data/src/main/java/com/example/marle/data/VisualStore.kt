package com.example.marle.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.io.FileOutputStream
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.max
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Фото оформления сущности (категории, кешбэка, банка) в приватном хранилище
 * приложения. В БД лежит только относительный путь: `content://` не переживает
 * перезагрузку и не попадает в бэкап, а UUID в имени исключает перепривязку
 * при импорте, где сущности получают новые id.
 */
interface VisualStore {
    /** Каталог с файлами фото: бэкап копирует его содержимое, импорт — восстанавливает. */
    val directory: File

    /** Копирует выбранное изображение в `filesDir/visuals`, возвращает относительный путь или "". */
    suspend fun save(uri: Uri): String

    /** Удаляет файл по относительному пути. Пустой путь и отсутствующий файл — no-op. */
    suspend fun delete(path: String)
}

@Singleton
class VisualStoreImpl @Inject constructor(
    @ApplicationContext private val context: Context
) : VisualStore {

    override val directory: File
        get() = File(context.filesDir, DIR)

    override suspend fun save(uri: Uri): String = withContext(Dispatchers.IO) {
        val relative = "$DIR/${UUID.randomUUID()}.jpg"
        val target = File(context.filesDir, relative)
        try {
            target.parentFile?.mkdirs()
            val decoded = decode(uri) ?: return@withContext ""
            // Копия в 512 px: полноразмерное фото из галереи в приватном каталоге
            // весит мегабайты и умножается на число категорий.
            val scaled = scaleDown(decoded)
            try {
                val oriented = applyExif(scaled, uri)
                try {
                    FileOutputStream(target).use { out ->
                        check(oriented.compress(Bitmap.CompressFormat.JPEG, QUALITY, out)) {
                            "JPEG compress failed"
                        }
                    }
                } finally {
                    if (oriented !== scaled) oriented.recycle()
                }
            } finally {
                scaled.recycle()
                if (scaled !== decoded) decoded.recycle()
            }
            relative
        } catch (_: Exception) {
            // Нечитаемый/битый файл не должен ронять сохранение сущности:
            // категория сохранится без фото, пользователь увидит иконку.
            target.delete()
            ""
        } catch (_: OutOfMemoryError) {
            target.delete()
            ""
        }
    }

    override suspend fun delete(path: String) = withContext(Dispatchers.IO) {
        if (path.isBlank() || !path.startsWith("$DIR/")) return@withContext
        File(context.filesDir, path).delete()
        Unit
    }

    private fun decode(uri: Uri): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, bounds)
        }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

        val options = BitmapFactory.Options().apply {
            inSampleSize = sampleSize(bounds.outWidth, bounds.outHeight)
        }
        return context.contentResolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, options)
        }
    }

    /** Степени двойки: BitmapFactory понимает только их, точный размер добивает [scaleDown]. */
    private fun sampleSize(width: Int, height: Int): Int {
        var sample = 1
        while (max(width, height) / sample > MAX_DIM * 2) sample *= 2
        return sample
    }

    private fun scaleDown(bitmap: Bitmap): Bitmap {
        val largest = max(bitmap.width, bitmap.height)
        if (largest <= MAX_DIM) return bitmap
        val ratio = MAX_DIM.toFloat() / largest
        return Bitmap.createScaledBitmap(
            bitmap,
            (bitmap.width * ratio).roundToInt().coerceAtLeast(1),
            (bitmap.height * ratio).roundToInt().coerceAtLeast(1),
            true
        )
    }

    private fun applyExif(bitmap: Bitmap, uri: Uri): Bitmap {
        val orientation = context.contentResolver.openInputStream(uri)?.use {
            ExifInterface(it).getAttributeInt(
                ExifInterface.TAG_ORIENTATION,
                ExifInterface.ORIENTATION_NORMAL
            )
        } ?: return bitmap
        val matrix = Matrix()
        when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
            ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
            ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.postScale(-1f, 1f)
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.postScale(1f, -1f)
            else -> return bitmap
        }
        return try {
            Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
        } catch (_: OutOfMemoryError) {
            bitmap
        }
    }

    private companion object {
        const val DIR = "visuals"
        const val MAX_DIM = 512
        const val QUALITY = 85
    }
}
