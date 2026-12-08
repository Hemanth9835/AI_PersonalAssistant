package com.praxis.orbit.input

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TextInputManagerTest {

    private val manager = TextInputManager(characterLimit = 50)

    @Test
    fun clampLengthTruncatesExcessCharacters() {
        val clamped = manager.clampLength("a".repeat(80))
        assertEquals(50, clamped.length)
    }

    @Test
    fun validateRejectsBlankText() {
        val result = manager.validate("   \n\t  ")
        assertTrue(result is PromptValidation.EmptyOrInvalid)
    }

    @Test
    fun validateCollapsesWhitespaceAndTrims() {
        val result = manager.validate("  Plan   my   day \n tomorrow  ")
        assertTrue(result is PromptValidation.Ready)
        assertEquals("Plan my day tomorrow", (result as PromptValidation.Ready).text)
    }
}
