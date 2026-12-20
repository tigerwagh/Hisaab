package com.girish.hisaab.data.di

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.preferencesDataStoreFile
import androidx.room.Room
import com.girish.hisaab.data.db.AppDatabase
import com.girish.hisaab.data.db.Migrations
import com.girish.hisaab.data.db.TxnRulesCallback
import com.girish.hisaab.data.db.dao.AlertLogDao
import com.girish.hisaab.data.db.dao.LimitDao
import com.girish.hisaab.data.db.dao.RawSmsDao
import com.girish.hisaab.data.db.dao.TxnDao
import com.girish.hisaab.data.repository.DataStoreSettingsRepository
import com.girish.hisaab.data.repository.RoomAlertLogRepository
import com.girish.hisaab.data.repository.RoomLimitRepository
import com.girish.hisaab.data.repository.RoomRawSmsRepository
import com.girish.hisaab.data.repository.RoomSpendRepository
import com.girish.hisaab.data.repository.RoomTransactionRunner
import com.girish.hisaab.data.repository.RoomTxnRepository
import com.girish.hisaab.domain.repository.AlertLogRepository
import com.girish.hisaab.domain.repository.LimitRepository
import com.girish.hisaab.domain.repository.RawSmsRepository
import com.girish.hisaab.domain.repository.SettingsRepository
import com.girish.hisaab.domain.repository.SpendRepository
import com.girish.hisaab.domain.repository.TransactionRunner
import com.girish.hisaab.domain.repository.TxnRepository
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
internal interface RepositoryModule {
    @Binds fun txns(impl: RoomTxnRepository): TxnRepository

    @Binds fun spend(impl: RoomSpendRepository): SpendRepository

    @Binds fun rawSms(impl: RoomRawSmsRepository): RawSmsRepository

    @Binds fun limits(impl: RoomLimitRepository): LimitRepository

    @Binds fun alertLog(impl: RoomAlertLogRepository): AlertLogRepository

    @Binds fun settings(impl: DataStoreSettingsRepository): SettingsRepository

    @Binds fun transactions(impl: RoomTransactionRunner): TransactionRunner
}

@Module
@InstallIn(SingletonComponent::class)
internal object StorageModule {
    @Provides
    @Singleton
    fun database(@ApplicationContext context: Context): AppDatabase =
        Room.databaseBuilder(context, AppDatabase::class.java, AppDatabase.NAME)
            .addCallback(TxnRulesCallback)
            .addMigrations(*Migrations.ALL)
            .build()

    @Provides
    fun txnDao(database: AppDatabase): TxnDao = database.txnDao()

    @Provides
    fun rawSmsDao(database: AppDatabase): RawSmsDao = database.rawSmsDao()

    @Provides
    fun limitDao(database: AppDatabase): LimitDao = database.limitDao()

    @Provides
    fun alertLogDao(database: AppDatabase): AlertLogDao = database.alertLogDao()

    @Provides
    @Singleton
    fun settingsStore(@ApplicationContext context: Context): DataStore<Preferences> = PreferenceDataStoreFactory.create(
        corruptionHandler = ReplaceFileCorruptionHandler { emptyPreferences() },
        produceFile = { context.preferencesDataStoreFile("settings") },
    )
}
