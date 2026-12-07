package com.praxis.orbit.modelmanager

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.first

private val Context.orbitModelDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "orbit_model_preferences"
)

data class ModelPreferencesRecord(
    val installedModelId: String? = null,
    val installedVersion: String? = null,
    val installedSha256: String? = null,
    val installedAtEpochMs: Long = 0L
)

interface ModelMetadataStore {
    suspend fun readRecord(): ModelPreferencesRecord
    suspend fun saveInstalledModel(manifest: ModelManifest, installedAtEpochMs: Long)
    suspend fun clearInstalledModel()
}

/**
 * Persists model installation state across launches using Jetpack DataStore.
 */
class DataStoreModelMetadataStore(
    private val context: Context
) : ModelMetadataStore {

    override suspend fun readRecord(): ModelPreferencesRecord {
        val prefs = context.orbitModelDataStore.data.first()
        return ModelPreferencesRecord(
            installedModelId = prefs[KEY_MODEL_ID],
            installedVersion = prefs[KEY_MODEL_VERSION],
            installedSha256 = prefs[KEY_MODEL_SHA256],
            installedAtEpochMs = prefs[KEY_INSTALLED_AT] ?: 0L
        )
    }

    override suspend fun saveInstalledModel(manifest: ModelManifest, installedAtEpochMs: Long) {
        context.orbitModelDataStore.edit { prefs ->
            prefs[KEY_MODEL_ID] = manifest.modelId
            prefs[KEY_MODEL_VERSION] = manifest.version
            prefs[KEY_MODEL_SHA256] = manifest.sha256
            prefs[KEY_INSTALLED_AT] = installedAtEpochMs
        }
    }

    override suspend fun clearInstalledModel() {
        context.orbitModelDataStore.edit { prefs ->
            prefs.remove(KEY_MODEL_ID)
            prefs.remove(KEY_MODEL_VERSION)
            prefs.remove(KEY_MODEL_SHA256)
            prefs.remove(KEY_INSTALLED_AT)
        }
    }

    private companion object {
        val KEY_MODEL_ID = stringPreferencesKey("installed_model_id")
        val KEY_MODEL_VERSION = stringPreferencesKey("installed_model_version")
        val KEY_MODEL_SHA256 = stringPreferencesKey("installed_model_sha256")
        val KEY_INSTALLED_AT = longPreferencesKey("installed_at_epoch_ms")
    }
}
