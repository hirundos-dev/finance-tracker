package com.example.financetrackercompose.di

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStoreFile
import androidx.room.Room
import com.example.financetrackercompose.data.CategoryDao
import com.example.financetrackercompose.data.CategoryRepository
import com.example.financetrackercompose.data.CategoryRepositoryImpl
import com.example.financetrackercompose.data.FinanceDatabase
import com.example.financetrackercompose.data.FinanceDatabase.Companion.MIGRATION_1_2
import com.example.financetrackercompose.data.FinanceDatabase.Companion.MIGRATION_2_3
import com.example.financetrackercompose.data.FinanceDatabase.Companion.MIGRATION_3_4
import com.example.financetrackercompose.data.FinanceDatabase.Companion.MIGRATION_4_5
import com.example.financetrackercompose.data.FinanceDatabase.Companion.MIGRATION_5_6
import com.example.financetrackercompose.data.FinanceDatabase.Companion.MIGRATION_6_7
import com.example.financetrackercompose.data.FinanceDatabase.Companion.MIGRATION_7_8
import com.example.financetrackercompose.data.FinanceDatabase.Companion.MIGRATION_8_9
import com.example.financetrackercompose.data.FinanceDatabase.Companion.MIGRATION_9_10
import com.example.financetrackercompose.data.FinanceDatabase.Companion.MIGRATION_10_11
import com.example.financetrackercompose.data.FinanceDatabase.Companion.seedDefaultCategory
import com.example.financetrackercompose.data.GoalDao
import com.example.financetrackercompose.data.GoalRepository
import com.example.financetrackercompose.data.GoalRepositoryImpl
import com.example.financetrackercompose.data.TransactionDao
import com.example.financetrackercompose.data.TransactionRepository
import com.example.financetrackercompose.data.TransactionRepositoryImpl
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): FinanceDatabase {
        return Room.databaseBuilder(
            context.applicationContext,
            FinanceDatabase::class.java,
            "finance_database"
        )
            .addCallback(seedDefaultCategory)
            .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6, MIGRATION_6_7, MIGRATION_7_8, MIGRATION_8_9, MIGRATION_9_10, MIGRATION_10_11)
            .build()
    }

    @Provides
    fun provideTransactionDao(database: FinanceDatabase): TransactionDao {
        return database.transactionDao()
    }

    @Provides
    fun provideCategoryDao(database: FinanceDatabase): CategoryDao {
        return database.categoryDao()
    }

    @Provides
    fun provideGoalDao(database: FinanceDatabase): GoalDao {
        return database.goalDao()
    }

    @Provides
    @Singleton
    fun provideCategoryRepository(
        categoryDao: CategoryDao
    ): CategoryRepository {
        return CategoryRepositoryImpl(categoryDao)
    }

    @Provides
    @Singleton
    fun provideTransactionRepository(
        transactionDao: TransactionDao
    ): TransactionRepository {
        return TransactionRepositoryImpl(
            transactionDao = transactionDao
        )
    }

    @Provides
    @Singleton
    fun provideGoalRepository(goalDao: GoalDao): GoalRepository {
        return GoalRepositoryImpl(goalDao)
    }

    @Provides
    @Singleton
    fun provideDataStore(@ApplicationContext context: Context): DataStore<Preferences> {
        return PreferenceDataStoreFactory.create(
            produceFile = { context.preferencesDataStoreFile("user_settings") }
        )
    }
}
