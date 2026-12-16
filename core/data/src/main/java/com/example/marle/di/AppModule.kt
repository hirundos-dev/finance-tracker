package com.example.marle.di

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStoreFile
import androidx.room.Room
import com.example.marle.data.BackupRestoreRepository
import com.example.marle.data.BackupRestoreRepositoryImpl
import com.example.marle.data.CarDao
import com.example.marle.data.CarRepository
import com.example.marle.data.CarRepositoryImpl
import com.example.marle.data.CashbackDao
import com.example.marle.data.CashbackRepository
import com.example.marle.data.CashbackRepositoryImpl
import com.example.marle.data.CategoryDao
import com.example.marle.data.CategoryRepository
import com.example.marle.data.CategoryRepositoryImpl
import com.example.marle.data.FinanceDatabase
import com.example.marle.data.FinanceDatabase.Companion.seedDefaultCategory
import com.example.marle.data.FinanceDatabase.Companion.seedCashbackPresets
import com.example.marle.data.FinanceDatabase.Companion.seedMerchants
import com.example.marle.data.GoalDao
import com.example.marle.data.GoalRepository
import com.example.marle.data.GoalRepositoryImpl
import com.example.marle.data.MerchantDao
import com.example.marle.data.MerchantRepository
import com.example.marle.data.MerchantRepositoryImpl
import com.example.marle.data.TaskDao
import com.example.marle.data.TaskRepository
import com.example.marle.data.TaskRepositoryImpl
import com.example.marle.data.TransactionDao
import com.example.marle.data.TransactionRepository
import com.example.marle.data.TransactionRepositoryImpl
import com.example.marle.data.VisualStore
import com.example.marle.data.VisualStoreImpl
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
            .addCallback(seedMerchants)
            .addMigrations(*FinanceDatabase.allMigrations())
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
    fun provideMerchantDao(database: FinanceDatabase): MerchantDao {
        return database.merchantDao()
    }

    @Provides
    fun provideTaskDao(database: FinanceDatabase): TaskDao {
        return database.taskDao()
    }

    @Provides
    fun provideCarDao(database: FinanceDatabase): CarDao {
        return database.carDao()
    }

    @Provides
    @Singleton
    fun provideCarRepository(carDao: CarDao): CarRepository {
        return CarRepositoryImpl(carDao)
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
    fun provideTaskRepository(taskDao: TaskDao): TaskRepository {
        return TaskRepositoryImpl(taskDao)
    }

    @Provides
    @Singleton
    fun provideMerchantRepository(merchantDao: MerchantDao): MerchantRepository {
        return MerchantRepositoryImpl(merchantDao)
    }

    @Provides
    @Singleton
    fun provideTransactionRunner(database: FinanceDatabase): TransactionRunner {
        return RoomTransactionRunner(database)
    }

    @Provides
    @Singleton
    fun provideVisualStore(@ApplicationContext context: Context): VisualStore {
        return VisualStoreImpl(context)
    }

    @Provides
    @Singleton
    fun provideBackupRestoreRepository(
        transactionRunner: TransactionRunner,
        transactionRepository: TransactionRepository,
        categoryRepository: CategoryRepository,
        goalRepository: GoalRepository,
        cashbackDao: CashbackDao,
        merchantRepository: MerchantRepository,
        taskRepository: TaskRepository,
        carRepository: CarRepository
    ): BackupRestoreRepository {
        return BackupRestoreRepositoryImpl(
            transactionRunner = transactionRunner,
            transactionRepository = transactionRepository,
            categoryRepository = categoryRepository,
            goalRepository = goalRepository,
            cashbackDao = cashbackDao,
            merchantRepository = merchantRepository,
            taskRepository = taskRepository,
            carRepository = carRepository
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
