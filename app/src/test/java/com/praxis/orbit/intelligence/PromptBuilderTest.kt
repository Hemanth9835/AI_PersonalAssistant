package com.praxis.orbit.intelligence

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PromptBuilderTest {

    @Test
    fun userPromptIncludesOneShotCanonicalV1SchemaAndNoInventionRule() {
        val standard = PromptBuilder.buildUserPrompt("  Meeting at 12  ", disableThinkingTag = false)
        assertFalse(standard.contains("/no_think"))
        assertTrue(standard.contains("\"schema_version\":\"1.0\""))
        assertTrue(standard.contains("Never invent missing dates, start_time"))
        assertTrue(standard.contains("Example:"))
        assertTrue(standard.contains("Input: \"Meeting at 12\""))
        assertFalse(standard.contains("short title"))
    }

    @Test
    fun userPromptPrependsNoThinkOnlyWhenRequested() {
        val qwen3 = PromptBuilder.buildUserPrompt("Meeting at 12", disableThinkingTag = true)
        assertTrue(qwen3.startsWith("/no_think"))
        assertTrue(qwen3.contains("Input: \"Meeting at 12\""))
    }
}
