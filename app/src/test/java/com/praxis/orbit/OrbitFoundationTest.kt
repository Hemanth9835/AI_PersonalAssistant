package com.praxis.orbit

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * M0 sanity checks for Orbit build metadata and package identity.
 */
class OrbitFoundationTest {

    @Test
    fun applicationIdMatchesOrbitNamespace() {
        assertEquals("com.praxis.orbit", BuildConfig.APPLICATION_ID)
    }

    @Test
    fun versionNameIsDefinedForM0() {
        assertTrue(BuildConfig.VERSION_NAME.startsWith("0.1.0"))
    }
}
