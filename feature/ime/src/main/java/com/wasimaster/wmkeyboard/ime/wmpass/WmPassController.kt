package com.wasimaster.wmkeyboard.ime.wmpass

import android.content.Context
import android.os.SystemClock
import android.text.InputType
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** What the WM Pass tool's text box is for. */
enum class WmPassTextField(val secret: Boolean = false) {
    /** The search over the vault: it narrows the list as it is typed. */
    SEARCH,

    /** A new login's name, username, password and website. */
    NAME,
    USERNAME,
    PASSWORD(secret = true),
    WEBSITE,

    /** The new password for the item that is open. */
    NEW_PASSWORD(secret = true),

    /** The master password, typed here to open a locked vault. */
    MASTER(secret = true),
}

/**
 * The text box the tool types into. Lives in `KeyboardUiState`, like
 * `TodoTextEntry`, because the keyboard's shared capture path (caret,
 * backspace, the strip) works on that state.
 */
data class WmPassTextEntry(val field: WmPassTextField, val text: String = "")

/** Which face the tool shows. */
enum class WmPassPage { LIST, ITEM, ADD, CHANGE, GENERATE }

/** The chips over the list, which narrow it without a search. */
enum class WmPassFilter { ALL, FOR_APP, FAVOURITES, LOGINS, CODES, CARDS, NOTES, OTHER }

/** Whether [row] belongs under [filter]. */
fun WmPassFilter.admits(row: VaultWire.Row): Boolean = when (this) {
    WmPassFilter.ALL -> true
    WmPassFilter.FOR_APP -> row.matches
    WmPassFilter.FAVOURITES -> row.favourite
    WmPassFilter.LOGINS -> row.kind == "login"
    WmPassFilter.CODES -> row.hasCode
    WmPassFilter.CARDS -> row.kind == "card"
    WmPassFilter.NOTES -> row.kind == "note"
    WmPassFilter.OTHER -> row.kind != "login" && row.kind != "card" && row.kind != "note"
}

/** A login being added, held here between its boxes and forgotten when the tool closes. */
data class WmPassDraft(
    val name: String = "",
    val username: String = "",
    val password: String = "",
    val website: String = "",
) {
    fun of(field: WmPassTextField): String = when (field) {
        WmPassTextField.NAME -> name
        WmPassTextField.USERNAME -> username
        WmPassTextField.PASSWORD -> password
        WmPassTextField.WEBSITE -> website
        else -> ""
    }

    fun with(field: WmPassTextField, text: String): WmPassDraft = when (field) {
        WmPassTextField.NAME -> copy(name = text)
        WmPassTextField.USERNAME -> copy(username = text)
        WmPassTextField.PASSWORD -> copy(password = text)
        WmPassTextField.WEBSITE -> copy(website = text)
        else -> this
    }

    val blank: Boolean get() = name.isBlank() && username.isBlank() && password.isEmpty() && website.isBlank()
}

/** A line the tool shows for a moment after something it was asked to do. */
enum class WmPassNotice(val failure: Boolean = false) {
    COPIED,
    COPY_FAILED(failure = true),
    TYPE_FAILED(failure = true),
    SAVED,
    SAVE_FAILED(failure = true),
    CHANGED,
    CHANGE_FAILED(failure = true),
    NO_PASSWORD(failure = true),
    GONE(failure = true),
    UNLOCKED,
    LOCKED,
    PROMPT_FAILED(failure = true),
    NEEDS_DOOR(failure = true),
    UNLOCK_FAILED(failure = true),
    FILL_NEXT,
    NO_USERNAME(failure = true),
}

/** A secret shown for a few seconds on an item's page: one field's value, gone at [until]. */
data class WmPassPeek(val id: String, val key: String, val value: String, val until: Long)

/** Everything the WM Pass panel draws, owned by [WmPassController]. */
data class WmPassUi(
    /** Null until WM Pass first answers. */
    val status: WmPassBridge.Status? = null,
    val rows: List<VaultWire.Row> = emptyList(),
    val query: String = "",
    val filter: WmPassFilter = WmPassFilter.ALL,
    val page: WmPassPage = WmPassPage.LIST,
    /** The item opened, with its secrets named but not held. */
    val item: VaultWire.Page? = null,
    val draft: WmPassDraft = WmPassDraft(),
    val newPassword: String = "",
    /** Whether a password being typed shows itself rather than dots. */
    val showPassword: Boolean = false,
    /** A save is on its way to WM Pass. */
    val busy: Boolean = false,
    val notice: WmPassNotice? = null,
    /** The field is in WM Pass itself, so Open in WM Pass would go nowhere. */
    val inPass: Boolean = false,
    /** The open vault's name. */
    val vault: String = "",
    /** Locked: whether WM Pass's fingerprint prompt can open it. */
    val fingerprint: Boolean = false,
    /** Locked after too many wrong passwords: when the next may be tried, by the wall clock; 0 for now. */
    val retryAt: Long = 0,
    /** A master password is on its way to WM Pass. */
    val unlocking: Boolean = false,
    /** Wrong passwords typed here since the tool opened; each one shakes the lock. */
    val wrongTries: Int = 0,
    /** When the vault last opened while the tool watched, by [SystemClock.elapsedRealtime]; 0 for never. */
    val openedAt: Long = 0,
    /** A secret shown on the item's page for a moment. */
    val peek: WmPassPeek? = null,
    /** The generator's latest password, on its own page. */
    val generated: String = "",
    /** The name of the app being typed in, for "Saved for …". */
    val appName: String = "",
)

sealed interface WmPassAction {
    data object Refresh : WmPassAction
    data object OpenApp : WmPassAction

    /** Sends what the master password box holds. */
    data object Unlock : WmPassAction
    data object Lock : WmPassAction
    data object StartSearch : WmPassAction
    data object ClearSearch : WmPassAction
    data class Filter(val filter: WmPassFilter) : WmPassAction
    data class Open(val id: String) : WmPassAction

    /** Back a face: an item, a new login or a new password to the list or the item. */
    data object Back : WmPassAction

    /** Types one field of the item [id], by its key on the item's page. */
    data class Type(val id: String, val key: String) : WmPassAction

    /** Has WM Pass copy one field of the item [id]. */
    data class Copy(val id: String, val key: String) : WmPassAction

    /** Shows a secret field of the item [id] for a few seconds, or hides it. */
    data class Peek(val id: String, val key: String) : WmPassAction

    /** The login [id] into the form: its username here, its password in the next box. */
    data class Fill(val id: String) : WmPassAction
    data object StartAdd : WmPassAction

    /** The generator's own page. */
    data object StartGenerate : WmPassAction

    /** Hands the keys to one box of the form. */
    data class Edit(val field: WmPassTextField) : WmPassAction

    /** The Done chip: the box keeps what it holds, and the keys go back. */
    data object TextDone : WmPassAction
    data object Generate : WmPassAction
    data object ToggleShow : WmPassAction
    data object Save : WmPassAction
}

/** What the WM Pass panel hands back; one bundle, see `ToolHoldCallbacks.wmPass`. */
data class WmPassCallbacks(
    val state: StateFlow<WmPassUi> = MutableStateFlow(WmPassUi()),
    val onAction: (WmPassAction) -> Unit = {},
)

