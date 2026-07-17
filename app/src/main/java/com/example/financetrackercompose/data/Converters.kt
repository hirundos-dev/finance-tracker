package com.example.financetrackercompose.data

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
}