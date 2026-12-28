package com.wasimaster.wmkeyboard.app

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.wasimaster.wmkeyboard.core.plugins.PluginAdoptResult
import com.wasimaster.wmkeyboard.core.plugins.PluginDraft
import com.wasimaster.wmkeyboard.core.plugins.PluginFile
import com.wasimaster.wmkeyboard.core.plugins.PluginLocales
import com.wasimaster.wmkeyboard.core.plugins.PluginManifest
import com.wasimaster.wmkeyboard.core.plugins.PluginManifestCodec
import com.wasimaster.wmkeyboard.core.plugins.PluginManifestResult
import com.wasimaster.wmkeyboard.core.plugins.PluginSnapshot
import com.wasimaster.wmkeyboard.core.plugins.PluginStore
import com.wasimaster.wmkeyboard.core.plugins.PluginText
import com.wasimaster.wmkeyboard.core.plugins.PluginWorkspace
import com.wasimaster.wmkeyboard.core.plugins.SnapshotReason
import com.wasimaster.wmkeyboard.R
import com.wasimaster.wmkeyboard.plugins.R as PluginsR
import kotlinx.serialization.json.JsonObject

/**
 * `my.` and the name in small letters, digits and dashes, numbered until nothing
 * in [taken] has it. A name with no Latin letters in it becomes `my.plugin`.
 */
internal fun uniquePluginId(name: String, taken: Set<String>): String {
    val slug = name.lowercase().replace(Regex("[^a-z0-9]+"), "-").trim('-').take(40).trim('-').ifBlank { "plugin" }
    val base = "my.$slug"
    if (base !in taken) return base
    var number = 2
    while ("$base-$number" in taken) number++
    return "$base-$number"
}

/** The plugin a new draft starts as: small, working, and in the house style. */
internal const val BLANK_PLUGIN_SCRIPT = """# A plugin draws a panel in the keyboard. render() says what the panel shows,
# and a button names the function that runs when it is pressed.

from wm import plugin, ui

state = plugin.state(count=0)

def add():
    state.count += 1

def render():
    with ui.column():
        ui.label(f"Pressed {state.count} times", style="title")
        ui.button("Press me", on_click=add, primary=True, id="add")
"""
