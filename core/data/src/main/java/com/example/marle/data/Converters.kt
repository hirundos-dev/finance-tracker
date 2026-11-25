package com.example.marle.data

import androidx.room.TypeConverter

class Converters {

    // Превращает enum TransactionType в String для сохранения в БД
    @TypeConverter
    fun fromTransactionType(type: TransactionType): String {
        return type.name  // TransactionType.INCOME → "INCOME"
    }

    // Превращает String из БД обратно в enum TransactionType
    @TypeConverter
    fun toTransactionType(name: String): TransactionType {
        return try {
            TransactionType.valueOf(name)
        } catch (e: IllegalArgumentException) {
            TransactionType.EXPENSE  // fallback для битых данных
        }
    }

    @TypeConverter
    fun fromTaskStatus(status: TaskStatus): String {
        return status.name
    }

    @TypeConverter
    fun toTaskStatus(name: String): TaskStatus {
        return try {
            TaskStatus.valueOf(name)
        } catch (e: IllegalArgumentException) {
            TaskStatus.TODO  // fallback для битых данных
        }
    }
}