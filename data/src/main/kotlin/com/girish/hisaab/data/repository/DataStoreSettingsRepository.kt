package com.girish.hisaab.data.repository

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import com.girish.hisaab.data.mapper.toDomain
import com.girish.hisaab.data.mapper.writeTo
import com.girish.hisaab.domain.model.AppSettings
import com.girish.hisaab.domain.repository.SettingsRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import javax.inject.Inject

internal class DataStoreSettingsRepository @Inject constructor(private val store: DataStore<Preferences>) :
    SettingsRepository {
    override val settings: Flow<AppSettings> = store.data.map { it.toDomain() }.distinctUntilChanged()

    override suspend fun update(transform: (AppSettings) -> AppSettings) {
        store.edit { prefs -> transform(prefs.toDomain()).writeTo(prefs) }
    }
}
