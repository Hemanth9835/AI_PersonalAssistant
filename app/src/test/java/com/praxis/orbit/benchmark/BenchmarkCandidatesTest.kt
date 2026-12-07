package com.praxis.orbit.benchmark

import com.praxis.orbit.modelmanager.ManifestValidationResult
import com.praxis.orbit.modelmanager.ModelManifestValidator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BenchmarkCandidatesTest {

    @Test
    fun allBudgetCandidatesPassManifestValidationAnd4GbCeiling() {
        val profile = BudgetPhoneProfile.DEFAULT_4GB_CPU_ONLY
        assertEquals(0, profile.gpuLayers)
        assertEquals(2, profile.threads)
        assertEquals(768, profile.contextSize)
        assertEquals(950, profile.maxAllowedPeakPssMb)

        assertTrue(BenchmarkCandidates.budgetTierCandidates.size >= 3)
        BenchmarkCandidates.budgetTierCandidates.forEach { candidate ->
            val validation = ModelManifestValidator.validate(
                manifest = candidate.manifest,
                currentAppVersion = "0.1.0-m3"
            )
            assertTrue(
                "Candidate ${candidate.manifest.modelId} failed manifest validation",
                validation is ManifestValidationResult.Valid
            )
            assertTrue(
                "Candidate ${candidate.manifest.modelId} exceeds 400 MB budget ceiling",
                profile.isCandidateWithinDownloadBudget(candidate.manifest.sizeBytes)
            )
        }
    }
}
