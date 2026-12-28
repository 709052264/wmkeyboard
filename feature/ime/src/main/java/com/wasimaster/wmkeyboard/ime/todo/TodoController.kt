package com.wasimaster.wmkeyboard.ime.todo

import android.content.Context
import com.wasimaster.wmkeyboard.core.settings.TodoSettings
import com.wasimaster.wmkeyboard.core.todo.TaskApp
import com.wasimaster.wmkeyboard.core.todo.TodoDue
import com.wasimaster.wmkeyboard.core.todo.TodoDuePreset
import com.wasimaster.wmkeyboard.core.todo.TodoProgress
import com.wasimaster.wmkeyboard.core.todo.TodoReminders
import com.wasimaster.wmkeyboard.core.todo.TodoStore
import com.wasimaster.wmkeyboard.core.todo.TodoTask
import com.wasimaster.wmkeyboard.core.directboot.DirectBoot
import com.wasimaster.wmkeyboard.core.util.safeQuantityString
import com.wasimaster.wmkeyboard.core.util.safeString
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File

/** What the panel's text box is for. */
enum class TodoTextField {
    /** A new top-level task. Enter adds it and leaves the box open for the next. */
    NEW,

    /** A new step under the task [TodoTextEntry.ref]. */
    NEW_STEP,

    /** The text of task [TodoTextEntry.ref], opened by a long press. */
    EDIT,

    /** What the user tells the AI about task [TodoTextEntry.ref] (#1388). Enter sends it. */
    ASK_AI,
}

/**
 * The text box the panel types into. Lives in `KeyboardUiState`, like
 * `ClockTextEntry`, because the keyboard's shared capture path (caret,
 * glide, suggestions, backspace) works on that state.
 */
data class TodoTextEntry(val field: TodoTextField, val text: String = "", val ref: Long = 0L)

/** One top-level task as the panel lists it, with its steps. */
data class TodoRow(val task: TodoTask, val steps: List<TodoTask>) {
    val progress: TodoProgress get() = TodoProgress(steps.count { it.done }, steps.size)
}

/** One line of the talk with the AI about a task (#1388). */
data class TodoAiMessage(
    val fromUser: Boolean,
    /** What the model reads back next turn: an answer keeps its JSON. */
    val text: String,
    /** What the panel shows: an answer without its JSON. */
    val shown: String = text,
)

/** The parts of a proposal the user can add, each with its own button. */
enum class TodoAiPart { STEPS, REWRITE, CALENDAR, POMODORO }

/**
 * The AI's help with one task (#1388), drawn over the list. The model may
 * only propose: [plan] is its newest proposal, and each part changes the
 * list, the calendar or the clock only when its button is pressed, and only
 * for [taskId].
 */
data class TodoAiUi(
    val taskId: Long,
    val taskText: String,
    val messages: List<TodoAiMessage> = emptyList(),
    val running: Boolean = false,
    /** The answer so far while [running], without its JSON. */
    val partial: String = "",
    val plan: com.wasimaster.wmkeyboard.core.tools.TodoAiPlan? = null,
    /** The parts of [plan] already added. */
    val applied: Set<TodoAiPart> = emptySet(),
    /** A line under the talk: what a button did, or why the AI could not answer. */
    val note: String? = null,
    val failed: Boolean = false,
)

/** What the Undo bar would put back. */
data class TodoUndo(val cleared: Boolean, val tasks: List<TodoTask>)

/** Where the task-app sync stands, for the header's sync button. */
data class TodoSyncUi(
    val enabled: Boolean = false,
    val running: Boolean = false,
    /** The last run could not read or write the task app. */
    val failed: Boolean = false,
)

/**
 * Everything the To-do panel draws, owned by [TodoController] rather than
 * `KeyboardUiState`, for the reason `ClockUi` gives.
 */
data class TodoUi(
    /** The store is attached: false before the first unlock. */
    val available: Boolean = false,
    val rows: List<TodoRow> = emptyList(),
    /** Top-level tasks with their steps open. Kept across visits, like the notes filter. */
    val expanded: Set<Long> = emptySet(),
    val openCount: Int = 0,
    val doneCount: Int = 0,
    val hideDone: Boolean = false,
    val undo: TodoUndo? = null,
    val sync: TodoSyncUi = TodoSyncUi(),
    /** The AI's help with one task, while it is open (#1388). */
    val ai: TodoAiUi? = null,
)

sealed interface TodoAction {

    /** The next of [com.wasimaster.wmkeyboard.core.todo.TodoRepeat.OFFERED], then off. */
    data class CycleRepeat(val id: Long) : TodoAction
    data class StartStep(val parentId: Long) : TodoAction
    data class Edit(val id: Long) : TodoAction

    /** The Done chip: whatever the box holds is kept, and the keys go back. */
    data object TextDone : TodoAction
    data object TextCancel : TodoAction
    data class Toggle(val id: Long) : TodoAction
    data class Expand(val id: Long) : TodoAction
    data class Delete(val id: Long) : TodoAction

    /** Types the task's text into the field. */
    data class Insert(val id: Long) : TodoAction

    /** A quick due date for the task being edited (#995); its words are kept too. */
    data class SetDue(val id: Long, val preset: TodoDuePreset) : TodoAction
    data object ClearDone : TodoAction
    data object ToggleHideDone : TodoAction
    data object Undo : TodoAction
    data object UndoDismiss : TodoAction
    data object SyncNow : TodoAction
    data object OpenSettings : TodoAction

    /** Opens the AI's help with task [id] (#1388) and hands the keys to its box. */
    data class AskAi(val id: Long) : TodoAction

    /** The keys back to the AI box, to answer it. */
    data object AiReply : TodoAction

    /** Adds one part of the AI's proposal, which the user has just seen. */
    data class AiApply(val part: TodoAiPart) : TodoAction

    /** Stops the answer being written. */
    data object AiStop : TodoAction

    /** Closes the AI's help; nothing it proposed and was not added is kept. */
    data object AiClose : TodoAction
}

/** What the To-do panel hands back; one bundle, see `ToolHoldCallbacks.todo`. */
data class TodoCallbacks(
    val state: StateFlow<TodoUi> = MutableStateFlow(TodoUi()),
    val onAction: (TodoAction) -> Unit = {},
)

