package com.example.marle.feature.backup

import android.content.ContentValues
import android.content.Context
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import com.example.marle.data.CashbackBackupData
import com.example.marle.data.Category
import com.example.marle.data.Goal
import com.example.marle.data.Merchant
import com.example.marle.data.Task
import com.example.marle.data.Transaction
import java.io.File
import java.io.InputStream
import com.example.marle.core.common.AndroidLogger

/**
 * Файловый ввод/вывод `.xlsx` (по образцу [CSVHelper]): запись в Downloads/marle
 * через MediaStore (API ≥ Q) или напрямую; вся (де)сериализация — в [XlsxWriter]
 * и [XlsxReader].
 */
object XlsxHelper {

    private const val MIME_XLSX = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
    private val logger = AndroidLogger.getLogger(XlsxHelper::class.java.name)

    fun exportToXlsx(
        context: Context,
        categories: List<Category>,
        transactions: List<Transaction>,
        goals: List<Goal> = emptyList(),
        cashback: CashbackBackupData = CashbackBackupData(),
        merchants: List<Merchant>? = null,
        tasks: List<Task> = emptyList()
    ): String? {
        return try {
            val fileName = "backup_${System.currentTimeMillis()}.xlsx"
            val bytes = XlsxWriter.write(categories, transactions, goals, cashback, merchants, tasks)

            val saved = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                saveToMediaStore(context, bytes, fileName)
            } else {
                saveToDownloads(bytes, fileName)
            }

            // Зеркало CSV: insert/openOutputStream могут вернуть null без исключения.
            if (saved) {
                fileName
            } else {
                logger.warning("exportToXlsx: file was not written")
                null
            }
        } catch (e: Exception) {
            logger.severe("exportToXlsx failed: ${e.message}")
            null
        }
    }

    fun importFromXlsx(inputStream: InputStream): BackupData =
        XlsxReader.read(inputStream.readBytes())

    private fun saveToMediaStore(context: Context, bytes: ByteArray, fileName: String): Boolean {
        val resolver = context.contentResolver
        val values = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
            put(MediaStore.MediaColumns.MIME_TYPE, MIME_XLSX)
            put(MediaStore.MediaColumns.RELATIVE_PATH, "${Environment.DIRECTORY_DOWNLOADS}/marle")
        }

        val uri = resolver.insert(MediaStore.Files.getContentUri("external"), values)
            ?: return false
        val outputStream = resolver.openOutputStream(uri)
            ?: return false
        outputStream.use { it.write(bytes) }
        return true
    }

    private fun saveToDownloads(bytes: ByteArray, fileName: String): Boolean {
        val downloadsDir =
            Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
        if (!downloadsDir.exists()) {
            downloadsDir.mkdirs()
        }

        File(downloadsDir, fileName).outputStream().use { it.write(bytes) }
        return true
    }
}