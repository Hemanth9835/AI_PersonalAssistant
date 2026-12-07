package com.praxis.orbit.input

sealed interface PromptValidation {
    data class Ready(val text: String) : PromptValidation
    data class EmptyOrInvalid(val message: String) : PromptValidation
}

/**
 * Cleans and checks prompt strings before sending them to the active SLMEngine.
 */
class TextInputManager(
    val characterLimit: Int = MAX_PROMPT_CHARS
) {

    fun clampLength(input: String): String = input.take(characterLimit)

    fun validate(input: String): PromptValidation {
        val collapsed = input.trim().replace(Regex("""\s+"""), " ")
        return when {
            collapsed.isEmpty() ->
                PromptValidation.EmptyOrInvalid("Type or speak a task first.")
            collapsed.length > characterLimit ->
                PromptValidation.EmptyOrInvalid("Prompt must stay within $characterLimit characters.")
            else -> PromptValidation.Ready(collapsed)
        }
    }

    companion object {
        const val MAX_PROMPT_CHARS = 1000
    }
}
