package com.praxis.orbit.permissions

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import androidx.core.content.ContextCompat

/**
 * Checks Android microphone permission status on demand for voice capture.
 */
class PermissionManager(private val appContext: Context) {

    fun isMicrophonePermissionGranted(): Boolean {
        val status = ContextCompat.checkSelfPermission(
            appContext,
            Manifest.permission.RECORD_AUDIO
        )
        return status == PackageManager.PERMISSION_GRANTED
    }
}
