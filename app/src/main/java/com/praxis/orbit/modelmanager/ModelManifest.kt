package com.praxis.orbit.modelmanager

import org.json.JSONObject
import java.net.URI
import java.util.Locale

/**
 * Versioned manifest describing a downloadable on-device SLM artifact.
 */
data class ModelManifest(
    val modelId: String,
    val displayName: String,
    val version: String,
    val runtime: String,
    val format: String,
    val fileName: String,
    val downloadUrl: String,
    val sizeBytes: Long,
    val sha256: String,
    val minimumAppVersion: String
) {
    fun toJson(): String {
        val json = JSONObject()
        json.put("model_id", modelId)
        json.put("display_name", displayName)
        json.put("version", version)
        json.put("runtime", runtime)
        json.put("format", format)
        json.put("file_name", fileName)
        json.put("download_url", downloadUrl)
        json.put("size_bytes", sizeBytes)
        json.put("sha256", sha256.lowercase(Locale.ROOT))
        json.put("minimum_app_version", minimumAppVersion)
        return json.toString(2)
    }

    companion object {
        fun fromJson(rawJson: String): Result<ModelManifest> = runCatching {
            val obj = JSONObject(rawJson)
            ModelManifest(
                modelId = obj.getString("model_id"),
                displayName = obj.optString("display_name", obj.getString("model_id")),
                version = obj.getString("version"),
                runtime = obj.getString("runtime"),
                format = obj.getString("format"),
                fileName = obj.getString("file_name"),
                downloadUrl = obj.getString("download_url"),
                sizeBytes = obj.getLong("size_bytes"),
                sha256 = obj.getString("sha256"),
                minimumAppVersion = obj.getString("minimum_app_version")
            )
        }
    }
}

sealed interface ManifestValidationResult {
    data object Valid : ManifestValidationResult
    data class Invalid(val reason: String) : ManifestValidationResult
}

/**
 * Validates manifest fields before downloading or installing model artifacts.
 */
object ModelManifestValidator {

    private const val MAX_MODEL_BYTES = 4L * 1024L * 1024L * 1024L
    private val SAFE_FILENAME_REGEX = Regex("^[A-Za-z0-9][A-Za-z0-9._-]{0,127}$")
    private val SHA256_REGEX = Regex("^[0-9a-fA-F]{64}$")

    fun validate(
        manifest: ModelManifest,
        currentAppVersion: String,
        allowLoopbackHttpForTests: Boolean = false
    ): ManifestValidationResult {
        if (manifest.modelId.isBlank()) {
            return ManifestValidationResult.Invalid("Manifest model_id must not be blank.")
        }
        if (manifest.displayName.isBlank()) {
            return ManifestValidationResult.Invalid("Manifest display_name must not be blank.")
        }
        if (manifest.version.isBlank()) {
            return ManifestValidationResult.Invalid("Manifest version must not be blank.")
        }
        if (manifest.runtime.isBlank() || manifest.format.isBlank()) {
            return ManifestValidationResult.Invalid("Manifest runtime and format must be specified.")
        }
        if (!isSafeFileName(manifest.fileName)) {
            return ManifestValidationResult.Invalid("Unsafe model file_name: ${manifest.fileName}")
        }
        if (!isAllowedDownloadUrl(manifest.downloadUrl, allowLoopbackHttpForTests)) {
            return ManifestValidationResult.Invalid("Model downloads must use a valid HTTPS URL.")
        }
        if (manifest.sizeBytes <= 0L || manifest.sizeBytes > MAX_MODEL_BYTES) {
            return ManifestValidationResult.Invalid("Model size_bytes is out of supported bounds.")
        }
        if (!SHA256_REGEX.matches(manifest.sha256)) {
            return ManifestValidationResult.Invalid("Manifest sha256 must be a 64-character hex string.")
        }
        if (!isAppVersionSupported(currentAppVersion, manifest.minimumAppVersion)) {
            return ManifestValidationResult.Invalid(
                "App version $currentAppVersion is below minimum required ${manifest.minimumAppVersion}."
            )
        }
        return ManifestValidationResult.Valid
    }

    fun isSafeFileName(fileName: String): Boolean {
        return SAFE_FILENAME_REGEX.matches(fileName) && !fileName.contains("..")
    }

    fun isAllowedDownloadUrl(rawUrl: String, allowLoopbackHttpForTests: Boolean = false): Boolean {
        val uri = runCatching { URI(rawUrl.trim()) }.getOrNull() ?: return false
        val scheme = uri.scheme?.lowercase(Locale.ROOT) ?: return false
        val host = uri.host?.lowercase(Locale.ROOT) ?: return false
        if (uri.userInfo != null) return false

        if (scheme == "https") return true
        if (allowLoopbackHttpForTests && scheme == "http" && (host == "localhost" || host == "127.0.0.1")) {
            return true
        }
        return false
    }

    fun isAppVersionSupported(currentVersion: String, minimumVersion: String): Boolean {
        val currentParts = parseNumericVersion(currentVersion) ?: return false
        val minParts = parseNumericVersion(minimumVersion) ?: return false
        for (i in 0 until 3) {
            val c = currentParts.getOrElse(i) { 0 }
            val m = minParts.getOrElse(i) { 0 }
            if (c > m) return true
            if (c < m) return false
        }
        return true
    }

    private fun parseNumericVersion(raw: String): List<Int>? {
        val core = raw.trim().substringBefore('-')
        val segments = core.split('.')
        if (segments.isEmpty()) return null
        val nums = segments.map { it.toIntOrNull() ?: return null }
        return listOf(
            nums.getOrElse(0) { 0 },
            nums.getOrElse(1) { 0 },
            nums.getOrElse(2) { 0 }
        )
    }
}
