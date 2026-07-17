package com.example.financetrackercompose.data

import androidx.room.Entity
import androidx.room.Fts4

@Fts4(contentEntity = Transaction::class, tokenizer = "unicode61")
@Entity(tableName = "transactions_fts")
data class TransactionFts(
    val category: String,
    val note: String
)
