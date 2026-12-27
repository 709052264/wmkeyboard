package com.wasimaster.wmkeyboard.app

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextRange
import com.wasimaster.wmkeyboard.core.plugins.PyCompletionItem
import com.wasimaster.wmkeyboard.core.plugins.PyDiagnostic
import com.wasimaster.wmkeyboard.core.plugins.PySeverity
import com.wasimaster.wmkeyboard.core.plugins.PythonNative

/** A suggestion as the code field lists it. */
internal fun PyCompletionItem.toCodeCompletion(): CodeCompletion = CodeCompletion(
    label = label,
    kind = when (kind) {
        "variable", "parameter" -> CodeCompletionKind.VARIABLE
        "function", "method" -> CodeCompletionKind.FUNCTION
        "module" -> CodeCompletionKind.MODULE
        "constant" -> CodeCompletionKind.CONSTANT
        "field" -> CodeCompletionKind.FIELD
        "keyword" -> CodeCompletionKind.KEYWORD
        "snippet" -> CodeCompletionKind.SNIPPET
        else -> CodeCompletionKind.VALUE
    },
    insert = insert,
    caret = if (caret in 0..insert.length) caret else insert.length,
    detail = detail,
    reopen = reopen,
    doc = doc,
)

/** A problem as the code field draws it, its words from [pyDiagnosticMessage]. */
internal fun PyDiagnostic.toCodeDiagnostic(): CodeDiagnostic = CodeDiagnostic(
    range = TextRange(span.start, span.end),
    severity = when (severity) {
        PySeverity.ERROR -> CodeSeverity.ERROR
        PySeverity.WARNING -> CodeSeverity.WARNING
        PySeverity.INFO -> CodeSeverity.INFO
    },
    messageRes = pyDiagnosticMessage(code),
    arg1 = args.getOrNull(0),
    arg2 = args.getOrNull(1),
    fix = fix,
)

/**
 * The symbol keys, in the order a Python author reaches for them: what a phone
 * keyboard hides behind a layer switch first, then the keywords.
 */
internal val PythonAccessoryKeys: List<AccessoryKey> = listOf(
    AccessoryKey("=", "=", "=="),
    AccessoryKey("(", "("),
    AccessoryKey(")", ")"),
    AccessoryKey(":", ":"),
    AccessoryKey("\"", "\""),
    AccessoryKey(",", ","),
    AccessoryKey(".", "."),
    AccessoryKey("[", "["),
    AccessoryKey("]", "]"),
    AccessoryKey("{", "{"),
    AccessoryKey("}", "}"),
    AccessoryKey("'", "'"),
    AccessoryKey("#", "# "),
    AccessoryKey("!=", "!="),
    AccessoryKey("<", "<", "<="),
    AccessoryKey(">", ">", ">="),
    AccessoryKey("+", "+", "+="),
    AccessoryKey("-", "-", "-="),
    AccessoryKey("*", "*", "**"),
    AccessoryKey("/", "/", "//"),
    AccessoryKey("%", "%"),
    AccessoryKey("_", "_"),
    AccessoryKey("def", "def "),
    AccessoryKey("return", "return "),
    AccessoryKey("if", "if "),
    AccessoryKey("elif", "elif "),
    AccessoryKey("else", "else:"),
    AccessoryKey("for", "for "),
    AccessoryKey("in", "in "),
    AccessoryKey("while", "while "),
    AccessoryKey("global", "global "),
    AccessoryKey("None", "None"),
    AccessoryKey("True", "True"),
    AccessoryKey("False", "False"),
    AccessoryKey("and", "and "),
    AccessoryKey("or", "or "),
    AccessoryKey("not", "not "),
)
