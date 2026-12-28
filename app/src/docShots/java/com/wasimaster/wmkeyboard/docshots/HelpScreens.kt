package com.wasimaster.wmkeyboard.docshots

import android.app.Application
import android.content.Intent
import android.net.Uri
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import com.github.takahirom.roborazzi.captureScreenRoboImage
import com.wasimaster.wmkeyboard.app.MainActivity
import com.wasimaster.wmkeyboard.app.SettingsHighlight
import com.wasimaster.wmkeyboard.core.settings.SettingLinkMode
import com.wasimaster.wmkeyboard.core.settings.SettingsDepth
import com.wasimaster.wmkeyboard.core.settings.SettingsRepository
import kotlinx.coroutines.runBlocking
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.ParameterizedRobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/** One picture of a settings screen: the route it opens and the state it opens in. */
class HelpScreenFrame(val label: String?, val route: String, val seed: suspend Seed.() -> Unit = {})

/** A settings-app help visual for the setting whose title resource is named [key]. */
class HelpScreen(val key: String, val kind: String, val frames: List<HelpScreenFrame>) {
    override fun toString(): String = key
}

/** [route] with [set] called with false and with true. */
private fun screenToggle(
    key: String,
    route: String,
    base: suspend Seed.() -> Unit = {},
    set: suspend SettingsRepository.(Boolean) -> Unit,
) = HelpScreen(
    key, HelpShot.COMPARE,
    listOf(
        HelpScreenFrame("common_off", route) { base(); repo.set(false) },
        HelpScreenFrame("common_on", route) { base(); repo.set(true) },
    ),
)

val HELP_SCREENS: List<HelpScreen> = listOf(
    screenToggle("accessibility_row_icons_title", "typing") { setSettingsRowIcons(it) },
    screenToggle("favourites_button_title", "typing") { setFavouritesButton(it) },
    screenToggle("toolai_hub_chat_button_everywhere_title", "typing") { setAiChatButtonEverywhere(it) },
    screenToggle("settings_switched_off_rows_title", "typing/gestures/glide") { setSwitchedOffRows(it) },
    screenToggle("settings_hidden_rows_title", "typing", base = { repo.setSettingsDepth(SettingsDepth.SIMPLE) }) { setHiddenSettingsRows(it) },
    HelpScreen(
        "settings_depth_title", HelpShot.GALLERY,
        listOf(
            HelpScreenFrame("settings_depth_simple", "typing") { repo.setSettingsDepth(SettingsDepth.SIMPLE) },
            HelpScreenFrame("settings_depth_standard", "typing") { repo.setSettingsDepth(SettingsDepth.STANDARD) },
            HelpScreenFrame("settings_depth_everything", "typing") { repo.setSettingsDepth(SettingsDepth.EVERYTHING) },
        ),
    ),
    HelpScreen(
        "about_setting_links_title", HelpShot.GALLERY,
        listOf(
            HelpScreenFrame("common_off", "accessibility") { repo.setSettingLinks(SettingLinkMode.OFF) },
            HelpScreenFrame("about_setting_links_button", "accessibility") { repo.setSettingLinks(SettingLinkMode.BUTTON) },
        ),
    ),
)
