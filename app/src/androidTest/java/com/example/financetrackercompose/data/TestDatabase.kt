package com.example.financetrackercompose.data

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider

object TestDatabase {
    fun create(): FinanceDatabase {
        val context = ApplicationProvider.getApplicationContext<Context>()
        return Room.inMemoryDatabaseBuilder(context, FinanceDatabase::class.java)
            .allowMainThreadQueries()
            .build()
    }
}
