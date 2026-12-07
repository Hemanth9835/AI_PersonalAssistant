package com.praxis.orbit.intelligence

import com.praxis.orbit.models.TaskResponse

/**
 * Replaceable boundary for on-device Small Language Model implementations.
 * M1 uses [MockSLMEngine]; M4 plugs in the benchmark-selected local runtime.
 */
interface SLMEngine {
    val engineName: String
    val isMock: Boolean

    suspend fun initialize(): Boolean

    suspend fun extractTasks(userInput: String): TaskResponse

    fun release()
}
