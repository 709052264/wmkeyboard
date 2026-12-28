package com.wasimaster.wmkeyboard.docshots

import androidx.compose.ui.test.junit4.createEmptyComposeRule
import com.github.takahirom.roborazzi.captureScreenRoboImage
import com.wasimaster.wmkeyboard.core.settings.SettingsRepository
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.ParameterizedRobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/** How a help picture is cut out of the screen it was taken from; build.py does the cutting. */
enum class HelpCrop(val id: String) {
    /** The keyboard, edge to edge, and nothing above it. */
    KEYBOARD("keyboard"),

    /**
     * The part of the keyboard that differs between the frames, moved out to
     * whole rows of keys. What an off/on comparison wants: the reader's eye is
     * put on the change. Where only the text in the field differs, the cut is
     * [TEXT]'s.
     */
    DIFF("diff"),

    /**
     * The line of the field that differs, set right over the part of the
     * keyboard that does: for a setting whose effect lands in the text.
     */
    TEXT("text"),

    /** The whole screen. */
    SCREEN("screen"),
}

/** One picture of a visual: the label it is shown under, and the keyboard state it is a picture of. */
class HelpFrameSpec(val label: String?, val shot: KbShot)

/**
 * The picture, clip or comparison for the setting whose title resource is
 * named [key]. Built with [still], [compare], [toggle], [gallery] or [clip].
 */
class HelpShot(
    val key: String,
    val kind: String,
    val frames: List<HelpFrameSpec>,
    val crop: HelpCrop,
    /** Extra screen above the keyboard to keep, in dp: a popup or the host's field. */
    val aboveDp: Int = 0,
) {
    override fun toString(): String = key

    companion object {
        const val STILL = "still"
        const val CLIP = "clip"
        const val COMPARE = "compare"
        const val GALLERY = "gallery"
    }
}

/** A frame's own seed on top of [this] shot's. */
private fun KbShot.seeded(extra: suspend Seed.() -> Unit): KbShot {
    val own = seed
    return copy(seed = {
        own()
        extra()
    })
}

/** [this] shot with [extra] run after its own seed: one option of a gallery on a docs shot's state. */
internal fun KbShot.seededWith(extra: suspend Seed.() -> Unit): KbShot = seeded(extra)

/** The docs screenshot [id], as a help frame: one keyboard state, drawn once for both. */
internal fun docs(id: String): KbShot = KB_SHOTS.first { it.id == id }

/** One picture of the keyboard in the state [shot] sets up. */
internal fun still(
    key: String,
    shot: KbShot = KbShot(""),
    crop: HelpCrop = HelpCrop.KEYBOARD,
    aboveDp: Int = 0,
) = HelpShot(key, HelpShot.STILL, listOf(HelpFrameSpec(null, shot)), crop, aboveDp)

/**
 * [base] with [off] applied beside [base] with [on] applied, cut to what
 * differs. The labels are "Off" and "On" unless [labels] names two string
 * resources, or two literal words behind a `=` ("=40%").
 */
internal fun compare(
    key: String,
    base: KbShot = KbShot(""),
    off: suspend Seed.() -> Unit,
    on: suspend Seed.() -> Unit,
    crop: HelpCrop = HelpCrop.DIFF,
    labels: Pair<String, String> = "common_off" to "common_on",
    aboveDp: Int = 0,
) = HelpShot(
    key, HelpShot.COMPARE,
    listOf(HelpFrameSpec(labels.first, base.seeded(off)), HelpFrameSpec(labels.second, base.seeded(on))),
    crop, aboveDp,
)

/** [compare] for a switch: [set] is the repository's setter, called with false and with true. */
internal fun toggle(
    key: String,
    base: KbShot = KbShot(""),
    crop: HelpCrop = HelpCrop.DIFF,
    aboveDp: Int = 0,
    set: suspend SettingsRepository.(Boolean) -> Unit,
) = compare(key, base, off = { repo.set(false) }, on = { repo.set(true) }, crop = crop, aboveDp = aboveDp)

/** One picture per option, each under the option's own name ([options] pairs a label with its state). */
internal fun gallery(
    key: String,
    vararg options: Pair<String, KbShot>,
    crop: HelpCrop = HelpCrop.KEYBOARD,
    aboveDp: Int = 0,
) = HelpShot(key, HelpShot.GALLERY, options.map { HelpFrameSpec(it.first, it.second) }, crop, aboveDp)

/** A few seconds of the keyboard in use: whatever [shot]'s steps do inside `record { }`. */
internal fun clip(
    key: String,
    shot: KbShot,
    crop: HelpCrop = HelpCrop.KEYBOARD,
    aboveDp: Int = 0,
) = HelpShot(key, HelpShot.CLIP, listOf(HelpFrameSpec(null, shot)), crop, aboveDp)

/** A plain field with [steps] run on the keyboard under it. */
internal fun typed(steps: KbSteps.() -> Unit) = KbShot("", steps = steps)
