package com.wasimaster.wmkeyboard.docshots

import com.wasimaster.wmkeyboard.core.clock.ClockConfig
import com.wasimaster.wmkeyboard.core.clock.ClockPrefs
import com.wasimaster.wmkeyboard.core.clock.WorldZone
import com.wasimaster.wmkeyboard.core.clipboard.ClipboardStore
import com.wasimaster.wmkeyboard.core.notes.NoteSort
import com.wasimaster.wmkeyboard.core.notes.NoteStore
import com.wasimaster.wmkeyboard.core.settings.AppSortOrder
import com.wasimaster.wmkeyboard.core.settings.ToolbarTool
import com.wasimaster.wmkeyboard.core.settings.VoiceBarSettings
import com.wasimaster.wmkeyboard.core.settings.EmojiTabMode
import com.wasimaster.wmkeyboard.core.settings.LanguagePickerStyle
import com.wasimaster.wmkeyboard.core.settings.NextWordAmount
import com.wasimaster.wmkeyboard.core.settings.NextWordSuggestions
import com.wasimaster.wmkeyboard.core.settings.ToolKey
import com.wasimaster.wmkeyboard.core.settings.NotesPanelLayout
import com.wasimaster.wmkeyboard.core.settings.NotesPanelStart
import com.wasimaster.wmkeyboard.core.settings.NumberGrouping
import com.wasimaster.wmkeyboard.core.settings.OneHandedSide
import com.wasimaster.wmkeyboard.core.layout.SymbolsPage
import com.wasimaster.wmkeyboard.core.settings.TransliterationHintMode
import com.wasimaster.wmkeyboard.core.script.NumeralSystem
import com.wasimaster.wmkeyboard.core.theme.KeyMaterialSpec
import com.wasimaster.wmkeyboard.core.theme.ThemeSpec
import com.wasimaster.wmkeyboard.core.theme.TouchBloomSpec
import com.wasimaster.wmkeyboard.core.todo.TodoStore
import com.wasimaster.wmkeyboard.ime.PanelMode
import com.wasimaster.wmkeyboard.core.settings.QrEccLevel
import com.wasimaster.wmkeyboard.core.layout.Key
import com.wasimaster.wmkeyboard.core.layout.KeyAction
import com.wasimaster.wmkeyboard.core.settings.ScreenVariant
import com.wasimaster.wmkeyboard.core.settings.ToolboxSort
import com.wasimaster.wmkeyboard.core.settings.BoardCorner
import com.wasimaster.wmkeyboard.core.settings.GlideCommitColor
import com.wasimaster.wmkeyboard.core.settings.GlideCommitColorScope
import com.wasimaster.wmkeyboard.core.settings.GlideDrawnLetters
import java.io.File

/*
 * Help pictures for tools that keep their state outside the settings store:
 * the clock (its own preferences), notes and the to-do list (their own JSON
 * files). Each seed writes that state first, the way the user's phone would
 * hold it, and the frames then differ in one setting only.
 */

private val cities = listOf(
    WorldZone("Europe/London", "London"),
    WorldZone("Asia/Tokyo", "Tokyo"),
    WorldZone("America/New_York", "New York"),
    WorldZone("Asia/Dhaka", "Dhaka"),
)

/**
 * The clock's whole config, written fresh: [ClockPrefs] caches it for the
 * life of the process, so a seed that only changed one field would inherit
 * whatever the test before it left.
 */
private fun Seed.clock(change: ClockConfig.() -> ClockConfig = { this }) {
    Unit
}

private fun clockOn(tab: String = "clocks") = typed { panel(PanelMode.CLOCK) }.seededWith { clock { copy(lastTab = tab) } }

private fun clockCompare(
    key: String,
    tab: String = "clocks",
    labels: Pair<String, String> = "common_off" to "common_on",
    off: ClockConfig.() -> ClockConfig,
    on: ClockConfig.() -> ClockConfig,
) = compare(
    key, typed { panel(PanelMode.CLOCK) },
    off = { clock { copy(lastTab = tab).off() } },
    on = { clock { copy(lastTab = tab).on() } },
    crop = HelpCrop.KEYBOARD, labels = labels,
)

/** A few notes, one pinned, one with a checklist, so every layout has something to lay out. */
private fun Seed.notes() {
    val file = File(context.filesDir, NoteStore.FILE_PATH)
    file.delete()
    file.parentFile?.mkdirs()
    val store = NoteStore(file)
    val now = System.currentTimeMillis()
    val hour = 3_600_000L
    store.add("Milk\nEggs\nBread\n- [x] Coffee\n- [ ] Apples", title = "Shopping", now = now - 30 * hour)
    val trip = store.add("# Trip to Sylhet\n\n**Train** at 7:40 from Kamalapur.\n\n- Tea garden\n- Ratargul", title = "Weekend plan", now = now - 5 * hour)
    store.setPinned(trip.id, true)
    store.add("Ask about the 3 pm meeting moving to Thursday.", title = "Work", now = now - 2 * hour)
    store.add("The book Rafi mentioned: *A Fine Balance*.", title = "Books", now = now - 50 * hour)
    store.save()
}

private val notesPanel = typed { panel(PanelMode.NOTES) }.seededWith { notes() }

/** Five tasks, two of them ticked, one due. */
private fun Seed.todos() {
    val file = File(context.filesDir, TodoStore.FILE_PATH)
    file.delete()
    file.parentFile?.mkdirs()
    val store = TodoStore(file)
    val now = System.currentTimeMillis()
    store.add("Pay the electricity bill", due = now - 3_600_000L)
    store.add("Call the dentist")
    store.add("Book train tickets")?.let { store.setDone(it.id, true) }
    store.add("Return library books")?.let { store.setDone(it.id, true) }
    store.add("Buy a birthday present")
    store.save()
}

private val todoPanel = typed { panel(PanelMode.TODO) }.seededWith { todos() }

private val emojiPanel = typed { panel(PanelMode.EMOJI) }
private val kaomojiTab = docs("emoji/kaomoji-tab")
/** A word half typed, so the strip has suggestions on it. */
private val strip = typed { type("hel") }

/** A plain theme for the theme editor's pictures: each option is this with one thing changed. */
private val plainTheme = ThemeSpec(id = "help-look-2", name = "Help")

/** Keys showing [theme], stored as a custom theme and put on. */
private fun dressed(theme: ThemeSpec, base: KbShot = KbShot("")) = base.seededWith {
    repo.upsertCustomTheme(theme)
    repo.setKeyboardThemeId(theme.id)
}

private fun capWith(change: KeyMaterialSpec.() -> KeyMaterialSpec) = dressed(plainTheme.copy(keyMaterial = KeyMaterialSpec(kind = "CAP").change()))

private fun bloom(motion: String) = dressed(plainTheme.copy(touchBloom = TouchBloomSpec(motion = motion)), typed { press("g") })

/** Two frames of [key], labelled Off and On unless [labels] says otherwise. */
private fun pair(key: String, off: KbShot, on: KbShot, crop: HelpCrop = HelpCrop.KEYBOARD, labels: Pair<String, String> = "common_off" to "common_on", aboveDp: Int = 0) =
    HelpShot(key, HelpShot.COMPARE, listOf(HelpFrameSpec(labels.first, off), HelpFrameSpec(labels.second, on)), crop, aboveDp)

private val toolboxOpen = typed { panel(PanelMode.TOOLBOX) }

/** Half way through a glide of "hello": the finger still down, the trail and the word above it showing. */
private val gliding = typed { glide("hello", lift = false) }.seededWith { repo.setGestureTyping(true) }

/** A clipboard history with a pinned clip, a formatted one and their source apps, open. */
private fun Seed.richClips() {
    val file = File(context.filesDir, "clipboard/history.json")
    file.delete()
    file.parentFile?.mkdirs()
    val store = ClipboardStore(file)
    val now = System.currentTimeMillis()
    store.add("Flat 4B, 27 Road 11, Banani, Dhaka", sourceApp = "Messages", now = now - 300_000)?.let { store.setPinned(it.id, true) }
    store.addHtml("Agenda: budget, hiring, launch date", html = "<b>Agenda:</b> budget, hiring, <i>launch date</i>", sourceApp = "Docs", now = now - 200_000)
    store.add("https://wmkeyboard.app/tools/clipboard/", sourceApp = "Browser", now = now - 100_000)
    store.add("Pick up milk and eggs on the way home\nand bread if they have it", sourceApp = "Notes", now = now - 50_000)
    store.save()
}

private val richClipboard = typed { panel(PanelMode.CLIPBOARD) }.seededWith { richClips() }

private fun on(layoutId: String, steps: KbSteps.() -> Unit = {}) = KbShot("", seed = { layout(layoutId) }, steps = steps)
private val avroTyping = on("builtin_avro") { type("prshn") }
private val pinyin = docs("languages/cjk-pinyin-candidate-strip")

/** The gallery tool open on [photoLibrary]'s made-up photos. */
private val galleryPanel = typed { panel(PanelMode.GALLERY); pause(1500); settle() }.seededWith { photoLibrary() }

private fun galleryCompare(key: String, crop: HelpCrop = HelpCrop.KEYBOARD, labels: Pair<String, String> = "common_off" to "common_on", set: (com.wasimaster.wmkeyboard.core.settings.GallerySettings, Boolean) -> com.wasimaster.wmkeyboard.core.settings.GallerySettings) =
    compare(key, galleryPanel, off = { repo.updateGallery { set(it, false) } }, on = { repo.updateGallery { set(it, true) } }, crop = crop, labels = labels)

