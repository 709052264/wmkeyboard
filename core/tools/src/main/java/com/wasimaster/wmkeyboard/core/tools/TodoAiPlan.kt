package com.wasimaster.wmkeyboard.core.tools

import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

/** One step the AI proposes for a to-do task (#1388), and how long it thinks it takes. */
data class TodoAiStep(val text: String, val minutes: Int?)

/**
 * What one answer about a to-do task proposes (#1388): the words to show,
 * a clearer wording for the task, the steps to split it into, and when the
 * user said they want to start. Nothing here changes the list: the panel
 * shows it, and each part lands only when the user presses its button.
 */
data class TodoAiPlan(
    /** The answer as the user reads it, with the JSON taken out. */
    val reply: String,
    val rewrite: String? = null,
    val steps: List<TodoAiStep> = emptyList(),
    /** `YYYY-MM-DDTHH:MM` or `YYYY-MM-DD`, as the model wrote it. */
    val start: String? = null,
) {

}

