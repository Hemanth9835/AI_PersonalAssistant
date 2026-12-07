package com.praxis.orbit.modelmanager

import kotlinx.coroutines.test.runTest
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.Dispatcher
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okhttp3.mockwebserver.RecordedRequest
import okio.Buffer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.security.MessageDigest
import java.util.concurrent.TimeUnit

class ModelManagerDownloadTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    private lateinit var server: MockWebServer

    private class FakeNetworkMonitor(var current: NetworkType) : NetworkMonitor {
        override fun currentNetworkType(): NetworkType = current
    }

    private class FakeMetadataStore : ModelMetadataStore {
        var record = ModelPreferencesRecord()
        override suspend fun readRecord(): ModelPreferencesRecord = record
        override suspend fun saveInstalledModel(manifest: ModelManifest, installedAtEpochMs: Long) {
            record = ModelPreferencesRecord(
                installedModelId = manifest.modelId,
                installedVersion = manifest.version,
                installedSha256 = manifest.sha256,
                installedAtEpochMs = installedAtEpochMs
            )
        }

        override suspend fun clearInstalledModel() {
            record = ModelPreferencesRecord()
        }
    }

    @Before
    fun setUp() {
        server = MockWebServer()
        server.start()
    }

    @After
    fun tearDown() {
        server.shutdown()
    }

    private fun sha256Hex(bytes: ByteArray): String {
        return MessageDigest.getInstance("SHA-256")
            .digest(bytes)
            .joinToString("") { "%02x".format(it) }
    }

    private fun createManager(
        storage: ModelStorage,
        network: NetworkMonitor,
        metadataStore: FakeMetadataStore,
        maxRetries: Int = 0
    ): ModelManager {
        val client = OkHttpClient.Builder()
            .connectTimeout(5, TimeUnit.SECONDS)
            .readTimeout(5, TimeUnit.SECONDS)
            .build()
        return ModelManager(
            storage = storage,
            downloader = ModelDownloader(
                client = client,
                maxRetries = maxRetries,
                retryDelayMillis = 10L,
                allowLoopbackHttpForTests = true
            ),
            verifier = ModelVerifier(),
            networkMonitor = network,
            metadataStore = metadataStore,
            appVersion = "0.1.0-m2",
            allowLoopbackHttpForTests = true
        )
    }

    private fun manifestFor(bytes: ByteArray, version: String = "1.0.0", path: String = "/model.bin"): ModelManifest {
        return ModelManifest(
            modelId = "orbit-bench-dummy",
            displayName = "Orbit Dummy SLM",
            version = version,
            runtime = "litert-lm",
            format = "litertlm",
            fileName = "orbit-$version.bin",
            downloadUrl = server.url(path).toString(),
            sizeBytes = bytes.size.toLong(),
            sha256 = sha256Hex(bytes),
            minimumAppVersion = "0.1.0"
        )
    }

    @Test
    fun neverDownloadsAutomaticallyWithoutExplicitConfirmation() = runTest {
        val payload = "orbit-model-bytes".repeat(100).toByteArray()
        val storage = ModelStorage(File(tempFolder.root, "models"))
        val network = FakeNetworkMonitor(NetworkType.WIFI_UNMETERED)
        val store = FakeMetadataStore()
        val manager = createManager(storage, network, store)
        val manifest = manifestFor(payload)

        manager.setCandidateManifest(manifest)
        val initial = manager.refreshState()
        assertTrue(initial is ModelInstallState.NotInstalled)

        val awaiting = manager.requestDownloadConfirmation()
        assertTrue(awaiting is ModelInstallState.AwaitingUserConfirmation)
        assertEquals(0, server.requestCount)
    }

    @Test
    fun blocksMeteredDownloadUnlessExplicitlyApproved() = runTest {
        val payload = "orbit-model-bytes".repeat(50).toByteArray()
        val storage = ModelStorage(File(tempFolder.root, "models"))
        val network = FakeNetworkMonitor(NetworkType.METERED_OR_CELLULAR)
        val store = FakeMetadataStore()
        val manager = createManager(storage, network, store)
        manager.setCandidateManifest(manifestFor(payload))

        val blocked = manager.confirmAndStartDownload(allowMetered = false)
        assertTrue(blocked is ModelInstallState.Error)
        assertEquals(ModelErrorType.METERED_CONFIRMATION_REQUIRED, (blocked as ModelInstallState.Error).errorType)
        assertEquals(0, server.requestCount)
    }

    @Test
    fun downloadsVerifiesAndInstallsAtomicallyThenWorksOffline() = runTest {
        val payload = "valid-orbit-weights-".repeat(500).toByteArray()
        val manifest = manifestFor(payload)
        server.enqueue(MockResponse().setResponseCode(200).setBody(Buffer().write(payload)))

        val storage = ModelStorage(File(tempFolder.root, "models"))
        val network = FakeNetworkMonitor(NetworkType.WIFI_UNMETERED)
        val store = FakeMetadataStore()
        val manager = createManager(storage, network, store)

        manager.setCandidateManifest(manifest)
        manager.requestDownloadConfirmation()
        val result = manager.confirmAndStartDownload(allowMetered = false)

        assertTrue(result is ModelInstallState.Installed)
        val installed = result as ModelInstallState.Installed
        assertEquals(manifest.version, installed.manifest.version)
        assertEquals(payload.size.toLong(), installed.modelFile.length())
        assertEquals("1.0.0", store.readRecord().installedVersion)

        // Verify offline availability with zero network calls
        network.current = NetworkType.OFFLINE
        val offlineState = manager.refreshState()
        assertTrue(offlineState is ModelInstallState.Installed)
        assertTrue((offlineState as ModelInstallState.Installed).isOffline)
    }

    @Test
    fun resumesInterruptedDownloadUsingHttpRangeHeader() = runTest {
        val fullPayload = ByteArray(4096) { idx -> (idx % 251).toByte() }
        val firstHalf = fullPayload.copyOfRange(0, 1500)
        val secondHalf = fullPayload.copyOfRange(1500, fullPayload.size)
        val manifest = manifestFor(fullPayload)

        var recordedRangeHeader: String? = null
        server.dispatcher = object : Dispatcher() {
            var attempt = 0
            override fun dispatch(request: RecordedRequest): MockResponse {
                attempt++
                return if (attempt == 1) {
                    // Simulate interrupted transfer by sending truncated body with mismatched length/EOF
                    MockResponse()
                        .setResponseCode(200)
                        .setHeader("Content-Length", fullPayload.size)
                        .setBody(Buffer().write(firstHalf))
                } else {
                    recordedRangeHeader = request.getHeader("Range")
                    MockResponse()
                        .setResponseCode(206)
                        .setHeader("Content-Range", "bytes 1500-${fullPayload.size - 1}/${fullPayload.size}")
                        .setBody(Buffer().write(secondHalf))
                }
            }
        }

        val storage = ModelStorage(File(tempFolder.root, "models"))
        val network = FakeNetworkMonitor(NetworkType.WIFI_UNMETERED)
        val store = FakeMetadataStore()
        val manager = createManager(storage, network, store, maxRetries = 0)
        manager.setCandidateManifest(manifest)

        // Attempt 1 fails mid-stream (OkHttp throws EOF/ProtocolException because Content-Length wasn't met)
        val firstOutcome = manager.confirmAndStartDownload(allowMetered = false)
        assertTrue(firstOutcome is ModelInstallState.Error)
        assertEquals(1500L, storage.existingPartialBytesFor(manifest))
        assertNull(storage.readInstalledManifest())

        // Attempt 2 resumes seamlessly from byte 1500
        val secondOutcome = manager.confirmAndStartDownload(allowMetered = false)
        assertEquals("bytes=1500-", recordedRangeHeader)
        assertTrue(secondOutcome is ModelInstallState.Installed)
        assertEquals(fullPayload.size.toLong(), (secondOutcome as ModelInstallState.Installed).modelFile.length())
    }

    @Test
    fun rejectsCorruptDownloadAndPreservesExistingInstalledModel() = runTest {
        val v1Payload = "v1-stable-model".repeat(100).toByteArray()
        val v2ExpectedPayload = "v2-updated-model".repeat(100).toByteArray()
        val v2TamperedPayload = v2ExpectedPayload.clone().apply { this[0] = 0x58 }

        val v1Manifest = manifestFor(v1Payload, version = "1.0.0", path = "/v1.bin")
        val v2Manifest = manifestFor(v2ExpectedPayload, version = "1.1.0", path = "/v2.bin")

        server.enqueue(MockResponse().setResponseCode(200).setBody(Buffer().write(v1Payload)))
        server.enqueue(MockResponse().setResponseCode(200).setBody(Buffer().write(v2TamperedPayload)))

        val storage = ModelStorage(File(tempFolder.root, "models"))
        val network = FakeNetworkMonitor(NetworkType.WIFI_UNMETERED)
        val store = FakeMetadataStore()
        val manager = createManager(storage, network, store)

        // Install v1 cleanly
        manager.setCandidateManifest(v1Manifest)
        assertTrue(manager.confirmAndStartDownload(false) is ModelInstallState.Installed)

        // Point to v2 -> requires explicit update confirmation
        manager.setCandidateManifest(v2Manifest)
        val confirmUpdate = manager.requestDownloadConfirmation()
        assertTrue(confirmUpdate is ModelInstallState.AwaitingUserConfirmation)
        assertTrue((confirmUpdate as ModelInstallState.AwaitingUserConfirmation).isUpdate)
        assertEquals("1.0.0", confirmUpdate.installedVersion)

        // Tampered v2 fails SHA-256 verification and discards corrupt partial
        val updateOutcome = manager.confirmAndStartDownload(false)
        assertTrue(updateOutcome is ModelInstallState.Error)
        assertEquals(ModelErrorType.VERIFICATION_FAILED, (updateOutcome as ModelInstallState.Error).errorType)
        assertEquals(0L, storage.existingPartialBytesFor(v2Manifest))

        // v1 remains intact in active storage!
        val activeManifest = storage.readInstalledManifest()
        assertNotNull(activeManifest)
        assertEquals("1.0.0", activeManifest?.version)
        assertNotNull(storage.getActiveModelFile(v1Manifest))
    }

    @Test
    fun offlineWithoutModelReturnsClearOfflineError() = runTest {
        val payload = "offline-check".toByteArray()
        val storage = ModelStorage(File(tempFolder.root, "models"))
        val network = FakeNetworkMonitor(NetworkType.OFFLINE)
        val store = FakeMetadataStore()
        val manager = createManager(storage, network, store)
        manager.setCandidateManifest(manifestFor(payload))

        val outcome = manager.confirmAndStartDownload(allowMetered = true)
        assertTrue(outcome is ModelInstallState.Error)
        assertEquals(ModelErrorType.OFFLINE, (outcome as ModelInstallState.Error).errorType)
        assertFalse(storage.activeMetadataFile.exists())
    }
}
