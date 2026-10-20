package com.example.marle.di

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStoreFile
import androidx.room.Room
import com.example.marle.data.BackupRestoreRepository
import com.example.marle.data.BackupRestoreRepositoryImpl
import com.example.marle.data.CashbackDao
import com.example.marle.data.CashbackRepository
import com.example.marle.data.CashbackRepositoryImpl
import com.example.marle.data.CategoryDao
import com.example.marle.data.CategoryRepository
import com.example.marle.data.CategoryRepositoryImpl
import com.example.marle.data.FinanceDatabase
import com.example.marle.data.FinanceDatabase.Companion.MIGRATION_1_2
import com.example.marle.data.FinanceDatabase.Companion.MIGRATION_2_3
import com.example.marle.data.FinanceDatabase.Companion.MIGRATION_3_4
import com.example.marle.data.FinanceDatabase.Companion.MIGRATION_4_5
import com.example.marle.data.FinanceDatabase.Companion.MIGRATION_5_6
import com.example.marle.data.FinanceDatabase.Companion.MIGRATION_6_7
import com.example.marle.data.FinanceDatabase.Companion.MIGRATION_7_8
import com.example.marle.data.FinanceDatabase.Companion.MIGRATION_8_9
import com.example.marle.data.FinanceDatabase.Companion.MIGRATION_9_10
import com.example.marle.data.FinanceDatabase.Companion.MIGRATION_10_11
import com.example.marle.data.FinanceDatabase.Companion.MIGRATION_11_12
import com.example.marle.data.FinanceDatabase.Companion.MIGRATION_12_13
import com.example.marle.data.FinanceDatabase.Companion.MIGRATION_13_14
import com.example.marle.data.FinanceDatabase.Companion.seedDefaultCategory
import com.example.marle.data.FinanceDatabase.Companion.seedCashbackPresets
import com.example.marle.data.GoalDao
import com.example.marle.data.GoalRepository
import com.example.marle.data.GoalRepositoryImpl
import com.example.marle.data.TransactionDao
import com.example.marle.data.TransactionRepository
import com.example.marle.data.TransactionRepositoryImpl
import com.example.marle.data.RoomTransactionRunner
import com.example.marle.data.TransactionRunner
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers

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
            .addCallback(seedCashbackPresets)
            .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6, MIGRATION_6_7, MIGRATION_7_8, MIGRATION_8_9, MIGRATION_9_10, MIGRATION_10_11, MIGRATION_11_12, MIGRATION_12_13, MIGRATION_13_14)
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
    fun provideCashbackDao(database: FinanceDatabase): CashbackDao {
        return database.cashbackDao()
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
    fun provideCashbackRepository(cashbackDao: CashbackDao): CashbackRepository {
        return CashbackRepositoryImpl(cashbackDao)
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
    fun provideTransactionRunner(database: FinanceDatabase): TransactionRunner {
        return RoomTransactionRunner(database)
    }

    @Provides
    @Singleton
    fun provideBackupRestoreRepository(
        transactionRunner: TransactionRunner,
        transactionRepository: TransactionRepository,
        categoryRepository: CategoryRepository,
        goalRepository: GoalRepository
    ): BackupRestoreRepository {
        return BackupRestoreRepositoryImpl(
            transactionRunner = transactionRunner,
            transactionRepository = transactionRepository,
            categoryRepository = categoryRepository,
            goalRepository = goalRepository
        )
    }

    @Provides
    @Singleton
    fun provideDataStore(@ApplicationContext context: Context): DataStore<Preferences> {
        return PreferenceDataStoreFactory.create(
            produceFile = { context.preferencesDataStoreFile("user_settings") }
        )
    }

    @Provides
    fun provideComputationDispatcher(): CoroutineDispatcher = Dispatchers.Default
}
