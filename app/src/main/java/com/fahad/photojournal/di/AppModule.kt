package com.fahad.photojournal.di

import android.content.Context
import androidx.room.Room
import com.fahad.photojournal.data.local.EntryDao
import com.fahad.photojournal.data.local.EntryDatabase
import com.fahad.photojournal.data.local.TripDao
import com.fahad.photojournal.data.backup.BackupManager
import com.fahad.photojournal.data.backup.JsonZipBackupManager
import com.fahad.photojournal.data.location.AndroidLocationService
import com.fahad.photojournal.data.location.LocationService
import com.fahad.photojournal.data.media.LocalPhotoStore
import com.fahad.photojournal.data.media.PhotoStore
import com.fahad.photojournal.data.reminder.ReminderScheduler
import com.fahad.photojournal.data.reminder.WorkManagerReminderScheduler
import com.fahad.photojournal.data.repository.EntryRepositoryImpl
import com.fahad.photojournal.data.repository.TripRepositoryImpl
import com.fahad.photojournal.data.settings.DataStoreSettingsRepository
import com.fahad.photojournal.data.settings.SettingsRepository
import com.fahad.photojournal.domain.repository.EntryRepository
import com.fahad.photojournal.domain.repository.TripRepository
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class BindingsModule {
    @Binds
    @Singleton
    abstract fun bindEntryRepository(impl: EntryRepositoryImpl): EntryRepository

    @Binds
    @Singleton
    abstract fun bindTripRepository(impl: TripRepositoryImpl): TripRepository

    @Binds
    @Singleton
    abstract fun bindPhotoStore(impl: LocalPhotoStore): PhotoStore

    @Binds
    @Singleton
    abstract fun bindLocationService(impl: AndroidLocationService): LocationService

    @Binds
    @Singleton
    abstract fun bindSettingsRepository(impl: DataStoreSettingsRepository): SettingsRepository

    @Binds
    @Singleton
    abstract fun bindReminderScheduler(impl: WorkManagerReminderScheduler): ReminderScheduler

    @Binds
    @Singleton
    abstract fun bindBackupManager(impl: JsonZipBackupManager): BackupManager
}

@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): EntryDatabase =
        Room.databaseBuilder(context, EntryDatabase::class.java, EntryDatabase.NAME)
            .addMigrations(EntryDatabase.MIGRATION_1_2)
            .build()

    @Provides
    fun provideEntryDao(database: EntryDatabase): EntryDao = database.entryDao()

    @Provides
    fun provideTripDao(database: EntryDatabase): TripDao = database.tripDao()
}
