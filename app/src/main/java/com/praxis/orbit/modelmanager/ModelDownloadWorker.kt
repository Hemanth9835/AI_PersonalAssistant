package com.praxis.orbit.modelmanager

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.Data
import androidx.work.WorkerParameters
import com.praxis.orbit.BuildConfig
import java.io.File

/**
 * WorkManager CoroutineWorker for resilient user-approved HTTPS model downloads.
 */
class ModelDownloadWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val manifestJson = inputData.getString(KEY_MANIFEST_JSON)
            ?: return Result.failure()
        val allowMetered = inputData.getBoolean(KEY_ALLOW_METERED, false)

        val manifest = ModelManifest.fromJson(manifestJson).getOrNull()
            ?: return Result.failure()

        val manager = ModelManager(
            storage = ModelStorage(File(applicationContext.filesDir, "models")),
            downloader = ModelDownloader(),
            verifier = ModelVerifier(),
            networkMonitor = AndroidNetworkMonitor(applicationContext),
            metadataStore = DataStoreModelMetadataStore(applicationContext),
            appVersion = BuildConfig.VERSION_NAME
        )

        manager.setCandidateManifest(manifest)
        manager.requestDownloadConfirmation()
        val outcomeState = manager.confirmAndStartDownload(allowMetered = allowMetered)

        return when (outcomeState) {
            is ModelInstallState.Installed -> Result.success()
            is ModelInstallState.Error -> if (outcomeState.retryable) Result.retry() else Result.failure()
            else -> Result.failure()
        }
    }

    companion object {
        const val KEY_MANIFEST_JSON = "manifest_json"
        const val KEY_ALLOW_METERED = "allow_metered"
        const val UNIQUE_WORK_NAME = "orbit_model_download"

        fun buildInputData(manifest: ModelManifest, allowMetered: Boolean): Data {
            return Data.Builder()
                .putString(KEY_MANIFEST_JSON, manifest.toJson())
                .putBoolean(KEY_ALLOW_METERED, allowMetered)
                .build()
        }
    }
}
