package com.praxis.orbit.modelmanager

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import okhttp3.Call
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.util.concurrent.TimeUnit
import kotlin.coroutines.coroutineContext

data class DownloadProgress(
    val downloadedBytes: Long,
    val totalBytes: Long,
    val attempt: Int
)

sealed interface DownloadOutcome {
    data class Completed(val file: File, val totalBytes: Long) : DownloadOutcome
    data class Cancelled(val partialBytes: Long) : DownloadOutcome
    data class Failed(
        val reason: String,
        val partialBytes: Long,
        val retryable: Boolean
    ) : DownloadOutcome
}

/**
 * OkHttp-based HTTPS model downloader supporting HTTP Range resume, progress updates,
 * immediate cancellation, and bounded retries on transient I/O errors.
 */
class ModelDownloader(
    private val client: OkHttpClient = defaultClient(),
    private val maxRetries: Int = 2,
    private val retryDelayMillis: Long = 1000L,
    private val allowLoopbackHttpForTests: Boolean = false
) {

    @Volatile
    private var activeCall: Call? = null

    @Volatile
    private var cancelRequested: Boolean = false

    fun cancelActiveDownload() {
        cancelRequested = true
        activeCall?.cancel()
    }

    suspend fun download(
        manifest: ModelManifest,
        partialFile: File,
        onProgress: (DownloadProgress) -> Unit
    ): DownloadOutcome {
        cancelRequested = false
        if (!ModelManifestValidator.isAllowedDownloadUrl(manifest.downloadUrl, allowLoopbackHttpForTests)) {
            return DownloadOutcome.Failed(
                reason = "Blocked non-HTTPS model download URL.",
                partialBytes = partialFile.takeIf { it.exists() }?.length() ?: 0L,
                retryable = false
            )
        }

        val existingLength = partialFile.takeIf { it.exists() }?.length() ?: 0L
        if (existingLength == manifest.sizeBytes) {
            onProgress(DownloadProgress(existingLength, manifest.sizeBytes, attempt = 1))
            return DownloadOutcome.Completed(partialFile, existingLength)
        }

        var lastError = "Download failed."
        for (attempt in 1..(maxRetries + 1)) {
            if (cancelRequested) {
                return DownloadOutcome.Cancelled(partialFile.takeIf { it.exists() }?.length() ?: 0L)
            }
            coroutineContext.ensureActive()
            try {
                val result = executeAttempt(manifest, partialFile, attempt, onProgress)
                if (result != null) return result
            } catch (ce: CancellationException) {
                throw ce
            } catch (io: IOException) {
                if (cancelRequested) {
                    return DownloadOutcome.Cancelled(partialFile.takeIf { it.exists() }?.length() ?: 0L)
                }
                lastError = io.message ?: "Network error while downloading model."
                if (attempt <= maxRetries) {
                    delay(retryDelayMillis * attempt)
                }
            } finally {
                activeCall = null
            }
        }

        return DownloadOutcome.Failed(
            reason = lastError,
            partialBytes = partialFile.takeIf { it.exists() }?.length() ?: 0L,
            retryable = true
        )
    }

    private suspend fun executeAttempt(
        manifest: ModelManifest,
        partialFile: File,
        attempt: Int,
        onProgress: (DownloadProgress) -> Unit
    ): DownloadOutcome? = withContext(Dispatchers.IO) {
        val currentOffset = if (partialFile.exists() && partialFile.length() < manifest.sizeBytes) {
            partialFile.length()
        } else {
            if (partialFile.exists() && partialFile.length() > manifest.sizeBytes) {
                partialFile.delete()
            }
            0L
        }

        val requestBuilder = Request.Builder().url(manifest.downloadUrl)
        if (currentOffset > 0L) {
            requestBuilder.header("Range", "bytes=$currentOffset-")
        }

        val call = client.newCall(requestBuilder.build())
        activeCall = call

        call.execute().use { response ->
            val code = response.code
            if (code == 416 && partialFile.exists() && partialFile.length() == manifest.sizeBytes) {
                return@withContext DownloadOutcome.Completed(partialFile, manifest.sizeBytes)
            }
            if (!response.isSuccessful && code != 206) {
                val retryable = code >= 500 || code == 429 || code == 408
                if (retryable && attempt <= maxRetries) {
                    throw IOException("Server returned HTTP $code")
                }
                return@withContext DownloadOutcome.Failed(
                    reason = "Download failed with HTTP $code",
                    partialBytes = partialFile.takeIf { it.exists() }?.length() ?: 0L,
                    retryable = retryable
                )
            }

            val body = response.body ?: throw IOException("Empty HTTP response body.")
            val isResumedAppend = (code == 206 && currentOffset > 0L)
            var totalDownloaded = if (isResumedAppend) currentOffset else 0L
            val expectedTotal = manifest.sizeBytes

            partialFile.parentFile?.mkdirs()
            onProgress(DownloadProgress(totalDownloaded, expectedTotal, attempt))

            FileOutputStream(partialFile, isResumedAppend).use { output ->
                val buffer = ByteArray(DOWNLOAD_BUFFER_BYTES)
                body.byteStream().use { input ->
                    while (true) {
                        if (cancelRequested) {
                            output.flush()
                            return@withContext DownloadOutcome.Cancelled(totalDownloaded)
                        }
                        coroutineContext.ensureActive()
                        val read = input.read(buffer)
                        if (read == -1) break
                        output.write(buffer, 0, read)
                        totalDownloaded += read
                        onProgress(DownloadProgress(totalDownloaded, expectedTotal, attempt))
                    }
                    output.flush()
                }
            }

            if (totalDownloaded < manifest.sizeBytes) {
                throw IOException(
                    "Incomplete transfer: received $totalDownloaded of ${manifest.sizeBytes} bytes."
                )
            }

            DownloadOutcome.Completed(partialFile, totalDownloaded)
        }
    }

    companion object {
        private const val DOWNLOAD_BUFFER_BYTES = 32 * 1024

        fun defaultClient(): OkHttpClient {
            return OkHttpClient.Builder()
                .connectTimeout(20, TimeUnit.SECONDS)
                .readTimeout(45, TimeUnit.SECONDS)
                .writeTimeout(20, TimeUnit.SECONDS)
                .followRedirects(true)
                .followSslRedirects(true)
                .build()
        }
    }
}
