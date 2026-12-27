package com.wasimaster.wmkeyboard.app

import android.text.format.DateUtils
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.wasimaster.wmkeyboard.core.ui.DisabledReason
import com.wasimaster.wmkeyboard.R
import com.wasimaster.wmkeyboard.core.ui.pluralStringResource
import com.wasimaster.wmkeyboard.core.ui.stringResource
import com.wasimaster.wmkeyboard.core.util.safeQuantityString
import com.wasimaster.wmkeyboard.core.util.safeString
import com.wasimaster.wmkeyboard.common.R as CommonR
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.Add
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.ExpandLess
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.ExpandMore
import com.wasimaster.wmkeyboard.core.plugins.PluginStore
import com.wasimaster.wmkeyboard.core.settings.SettingsDefaults
import com.wasimaster.wmkeyboard.core.settings.SettingsRepository
import com.wasimaster.wmkeyboard.core.todo.TaskApp
import com.wasimaster.wmkeyboard.core.todo.TaskListInfo
import com.wasimaster.wmkeyboard.core.todo.TodoProviderSync
import com.wasimaster.wmkeyboard.core.todo.TodoStore
import com.wasimaster.wmkeyboard.core.todo.TodoSyncResult
import com.wasimaster.wmkeyboard.core.todo.TodoTask
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/*
 * The To-do tool's screens in the settings app (#920): the list, and the
 * tool's own page with the task-app sync and the plugin import.
 *
 * Both open the file the keyboard writes, `todo/tasks.json`, through
 * [TodoStore], and re-read it when the screen comes back to the foreground.
 * Every change runs on one worker thread, the keyboard's rule, so the sync
 * this screen starts never meets an edit halfway.
 */

internal const val TODO_ROUTE = "todo"

// ---- the list ----

/** One task, or one step indented under its task. The box ticks; a long press or a swipe edits or deletes. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun TodoRow(
    task: TodoTask,
    steps: List<TodoTask>,
    open: Boolean,
    step: Boolean = false,
    onTick: () -> Unit,
    onOpen: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    val delete = deleteSwipeAction(stringResource(R.string.todo_delete_action), onDelete)
    val editLabel = stringResource(R.string.todo_edit_desc)
    SwipeActionsRow(actions = listOf(delete), fullSwipe = delete) {
        Box(
            Modifier
                .fillMaxWidth()
                .combinedClickable(onClick = onOpen, onLongClick = onEdit, onLongClickLabel = editLabel)
                .padding(start = if (step) 32.dp else 0.dp),
        ) {
            WmRow(
                title = task.text,
                titleContent = {
                    Text(
                        task.text,
                        style = MaterialTheme.typography.bodyLarge,
                        color = if (task.done) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                        textDecoration = if (task.done) TextDecoration.LineThrough else null,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                leading = { Checkbox(checked = task.done, onCheckedChange = { onTick() }) },
                trailing = if (!step) ({
                    Icon(
                        if (open) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                        contentDescription = stringResource(if (open) R.string.todo_collapse_desc else R.string.todo_expand_desc),
                    )
                }) else null,
                supporting = todoSupporting(task, steps),
            )
        }
    }
}

/** The due date and the step count under a task's words, or null when it has neither. */
@Composable
private fun todoSupporting(task: TodoTask, steps: List<TodoTask>): (@Composable () -> Unit)? {
    val due = task.due
    if (due == null && steps.isEmpty()) return null
    val now = System.currentTimeMillis()
    val dueText = due?.let {
        val text = formatTodoDue(LocalContext.current, it, task.dueAllDay)
        stringResource(if (task.overdue(now)) R.string.todo_overdue_label else R.string.todo_due_label, text)
    }
    val stepText = if (steps.isEmpty()) null else stringResource(R.string.todo_steps_progress, steps.count { it.done }, steps.size)
    val line = listOfNotNull(dueText, stepText).joinToString(" · ")
    val overdue = task.overdue(now)
    return {
        Text(
            line,
            style = MaterialTheme.typography.bodyMedium,
            color = if (overdue) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

internal fun formatTodoDue(context: android.content.Context, due: Long, allDay: Boolean): String {
    val flags = DateUtils.FORMAT_SHOW_DATE or DateUtils.FORMAT_ABBREV_MONTH or
        (if (allDay) DateUtils.FORMAT_UTC else DateUtils.FORMAT_SHOW_TIME)
    return DateUtils.formatDateTime(context, due, flags)
}

// ---- the tool's own page ----

private fun TaskApp.labelRes(): Int = when (this) {
    TaskApp.OPENTASKS -> R.string.tooldetail_todo_app_opentasks
    TaskApp.TASKS_ORG -> R.string.tooldetail_todo_app_tasks_org
}

