package com.wasimaster.wmkeyboard.core.plugins

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.put

/** A half-open stretch of the source, in UTF-16 offsets. */
data class PySpan(val start: Int, val end: Int)

enum class PySeverity { ERROR, WARNING, INFO }

/** One problem. [code] names its message (`py_diag_<code>` in the app); [args] fill it. */
data class PyDiagnostic(
    val code: String,
    val severity: PySeverity,
    val span: PySpan,
    val args: List<String>,
    /** What one tap does about it, when there is one obvious thing. */
    val fix: PyFix? = null,
)

/** A change that settles a diagnostic: to the script, or to plugin.json. */
sealed interface PyFix {
    /** Put [text] in place of the diagnostic's span. */
    data class Replace(val text: String) : PyFix

    /** Insert [text] at [at]. */
    data class Insert(val at: Int, val text: String) : PyFix

    /** Add the permission [wire] to plugin.json. */
    data class Permission(val wire: String) : PyFix

    /** Add [host] to plugin.json's hosts. */
    data class Host(val host: String) : PyFix

    /** Declare the provider [tool]/[id] in plugin.json. */
    data class Provider(val tool: String, val id: String) : PyFix

    /** List the selection action [id] in plugin.json. */
    data class Action(val id: String) : PyFix

    /** Set plugin.json's tool.keyword to [word]. */
    data class Keyword(val word: String) : PyFix

    /** Add a text setting [key] to plugin.json. */
    data class Setting(val key: String) : PyFix
}

data class PyCompletionItem(
    val label: String,
    /** variable, parameter, function, method, module, constant, field, keyword, snippet or value. */
    val kind: String,
    val insert: String,
    /** Where the caret goes, as an offset into [insert]. */
    val caret: Int,
    val detail: String?,
    val docPath: String?,
    /** Its doc, one paragraph. */
    val doc: String? = null,
    /** Choosing it leaves a blank with suggestions of its own, so the list opens again. */
    val reopen: Boolean = false,
)

/** Why a rename cannot take a name. */
enum class PyRenameProblem { NOT_A_NAME, KEYWORD, BUILTIN, TAKEN, API, HOOK }

