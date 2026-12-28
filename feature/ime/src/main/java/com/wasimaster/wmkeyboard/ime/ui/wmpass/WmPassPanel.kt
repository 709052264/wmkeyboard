package com.wasimaster.wmkeyboard.ime.ui.wmpass

import android.os.SystemClock
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wasimaster.wmkeyboard.core.icons.symbols.automirrored.outlined.ArrowBack
import com.wasimaster.wmkeyboard.core.icons.symbols.automirrored.outlined.KeyboardTab
import com.wasimaster.wmkeyboard.core.icons.symbols.filled.Star
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.Add
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.Autorenew
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.Badge
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.CheckCircle
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.ChevronRight
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.Close
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.ContentCopy
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.Description
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.ErrorOutline
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.Fingerprint
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.Key
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.Keyboard
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.Link
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.Lock
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.LockOpen
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.Notes
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.OpenInNew
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.Password
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.Payments
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.Person
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.Pin
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.Restore
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.Search
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.Shield
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.StickyNote2
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.Storage
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.Tag
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.Terminal
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.VerifiedUser
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.Visibility
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.VisibilityOff
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.VpnKey
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.Wifi
import com.wasimaster.wmkeyboard.core.theme.FrostSurface
import com.wasimaster.wmkeyboard.core.ui.pluralStringResource
import com.wasimaster.wmkeyboard.core.ui.stringResource
import com.wasimaster.wmkeyboard.ime.FocusRegion
import com.wasimaster.wmkeyboard.ime.KeyboardUiState
import com.wasimaster.wmkeyboard.ime.PanelMode
import com.wasimaster.wmkeyboard.ime.R
import com.wasimaster.wmkeyboard.ime.ui.FullBleedTool
import com.wasimaster.wmkeyboard.ime.ui.IconHint
import com.wasimaster.wmkeyboard.ime.ui.KbTheme
import com.wasimaster.wmkeyboard.ime.ui.LocalKbTheme
import com.wasimaster.wmkeyboard.ime.ui.LocalKeyPressFeedback
import com.wasimaster.wmkeyboard.ime.ui.PanelFocusTarget
import com.wasimaster.wmkeyboard.ime.ui.ToolPanelChip
import com.wasimaster.wmkeyboard.ime.ui.cardShape
import com.wasimaster.wmkeyboard.ime.ui.chipBorder
import com.wasimaster.wmkeyboard.ime.ui.chipShape
import com.wasimaster.wmkeyboard.ime.ui.focusRing
import com.wasimaster.wmkeyboard.ime.ui.frostGlass
import com.wasimaster.wmkeyboard.ime.ui.kit.ActionBar
import com.wasimaster.wmkeyboard.ime.ui.kit.KitAction
import com.wasimaster.wmkeyboard.ime.ui.kit.LocalPanelHeader
import com.wasimaster.wmkeyboard.ime.ui.kit.MiniRing
import com.wasimaster.wmkeyboard.ime.ui.kit.PanelField
import com.wasimaster.wmkeyboard.ime.ui.kit.PanelFieldButton
import com.wasimaster.wmkeyboard.ime.ui.kit.PanelHeaderGap
import com.wasimaster.wmkeyboard.ime.ui.kit.PanelMetrics
import com.wasimaster.wmkeyboard.ime.ui.kit.panelHeaderField
import com.wasimaster.wmkeyboard.ime.ui.kit.popIn
import com.wasimaster.wmkeyboard.ime.ui.kit.pressScale
import com.wasimaster.wmkeyboard.ime.ui.maxContrastOn
import com.wasimaster.wmkeyboard.ime.wmpass.VaultWire
import com.wasimaster.wmkeyboard.ime.wmpass.WmPassAction
import com.wasimaster.wmkeyboard.ime.wmpass.WmPassBridge
import com.wasimaster.wmkeyboard.ime.wmpass.WmPassCallbacks
import com.wasimaster.wmkeyboard.ime.wmpass.WmPassFilter
import com.wasimaster.wmkeyboard.ime.wmpass.WmPassNotice
import com.wasimaster.wmkeyboard.ime.wmpass.WmPassPage
import com.wasimaster.wmkeyboard.ime.wmpass.WmPassTextEntry
import com.wasimaster.wmkeyboard.ime.wmpass.WmPassTextField
import com.wasimaster.wmkeyboard.ime.wmpass.WmPassUi
import com.wasimaster.wmkeyboard.ime.wmpass.admits
import kotlin.math.abs
import kotlin.math.ln
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlinx.coroutines.delay

/** What a secret shows in place of itself. */
private const val DOTS = "••••••••"

// ---- headers ----

/** The search pill, which hands the keys to the panel's box, then New password, Add a login and Lock. */
@Composable
private fun RowScope.ListHeader(ui: WmPassUi, act: (WmPassAction) -> Unit) {
    val kb = LocalKbTheme.current
    val clearable = ui.query.isNotEmpty()
    PanelField(
        query = ui.query,
        placeholder = stringResource(R.string.ime_wmpass_search_hint),
        active = false,
        textColor = kb.chipText,
        placeholderColor = kb.secondaryText,
        modifier = panelHeaderField(),
        icon = Icons.Outlined.Search,
        onClick = { act(WmPassAction.StartSearch) },
        endInset = if (clearable) PanelMetrics.FieldButtonInset else PanelMetrics.FieldInset,
    ) {
        if (clearable) {
            PanelFieldButton(
                Icons.Outlined.Close,
                stringResource(R.string.ime_wmpass_clear_search_desc),
                tint = kb.secondaryText,
            ) { act(WmPassAction.ClearSearch) }
        }
    }
    HeaderButton(Icons.Outlined.Password, stringResource(R.string.ime_wmpass_generate)) { act(WmPassAction.StartGenerate) }
    PanelHeaderGap()
    HeaderButton(Icons.Outlined.Add, stringResource(R.string.ime_wmpass_add)) { act(WmPassAction.StartAdd) }
    PanelHeaderGap()
    HeaderButton(Icons.Outlined.Lock, stringResource(R.string.ime_wmpass_lock)) { act(WmPassAction.Lock) }
}

/** While the keys type into the panel, the header is the box, then Next, Done or Unlock. */
@Composable
private fun RowScope.TypingHeader(entry: WmPassTextEntry, ui: WmPassUi, act: (WmPassAction) -> Unit) {
    val kb = LocalKbTheme.current
    val masked = entry.field.secret && (entry.field == WmPassTextField.MASTER || !ui.showPassword)
    PanelField(
        query = if (masked) "•".repeat(entry.text.length) else entry.text,
        placeholder = hintFor(entry.field),
        active = true,
        textColor = kb.chipText,
        placeholderColor = kb.secondaryText,
        modifier = panelHeaderField(),
        icon = when (entry.field) {
            WmPassTextField.SEARCH -> Icons.Outlined.Search
            WmPassTextField.MASTER -> Icons.Outlined.Lock
            WmPassTextField.PASSWORD, WmPassTextField.NEW_PASSWORD -> Icons.Outlined.Password
            WmPassTextField.USERNAME -> Icons.Outlined.Person
            WmPassTextField.WEBSITE -> Icons.Outlined.Link
            WmPassTextField.NAME -> Icons.Outlined.Tag
        },
    )
    when (entry.field) {
        WmPassTextField.MASTER -> ToolPanelChip(
            stringResource(R.string.ime_wmpass_unlock),
            selected = true,
            enabled = entry.text.isNotEmpty() && !ui.unlocking,
        ) { act(WmPassAction.Unlock) }
        WmPassTextField.NAME, WmPassTextField.USERNAME, WmPassTextField.PASSWORD -> ToolPanelChip(stringResource(R.string.ime_wmpass_next)) {
            act(
                WmPassAction.Edit(
                    when (entry.field) {
                        WmPassTextField.NAME -> WmPassTextField.USERNAME
                        WmPassTextField.USERNAME -> WmPassTextField.PASSWORD
                        else -> WmPassTextField.WEBSITE
                    },
                ),
            )
        }
        else -> ToolPanelChip(stringResource(R.string.ime_wmpass_done), selected = true) { act(WmPassAction.TextDone) }
    }
    PanelHeaderGap()
}

// ---- locked ----

private fun formatWait(seconds: Long): String = "%d:%02d".format(seconds / 60, seconds % 60)

// ---- the list ----

@Composable
private fun FilterChip(label: String, count: Int, selected: Boolean, onClick: () -> Unit) {
    val kb = LocalKbTheme.current
    val feedback = LocalKeyPressFeedback.current
    val shape = kb.chipShape()
    val source = remember { MutableInteractionSource() }
    Row(
        Modifier
            .height(28.dp)
            .pressScale(source, kb.motion.any)
            .clip(shape)
            .frostGlass(kb, shape, FrostSurface.CHIPS)
            .background(if (selected) kb.chipActive else kb.chip)
            .chipBorder(kb, shape)
            .clickable(interactionSource = source, indication = null) {
                feedback()
                onClick()
            }
            .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, color = if (selected) kb.chipActiveText else kb.chipText, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
        Spacer(Modifier.width(5.dp))
        Text(
            count.toString(),
            color = (if (selected) kb.chipActiveText else kb.secondaryText).copy(alpha = 0.75f),
            fontSize = 11.sp,
            style = androidx.compose.ui.text.TextStyle(fontFeatureSettings = "tnum"),
            maxLines = 1,
        )
    }
}

@Composable
private fun SectionLabel(text: String, accent: Boolean) {
    val kb = LocalKbTheme.current
    Text(
        text.uppercase(),
        color = if (accent) kb.accent else kb.secondaryText,
        fontSize = 10.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 0.9.sp,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.padding(start = 14.dp, end = 14.dp, top = 6.dp, bottom = 4.dp),
    )
}

/**
 * One item: its mark, name and the line under it, which opens it. A login
 * wears its fields as small round buttons that type straight away; opening
 * the tool was the first of the two taps.
 */
@Composable
private fun ItemRow(row: VaultWire.Row, focused: Boolean, modifier: Modifier, act: (WmPassAction) -> Unit) {
    val kb = LocalKbTheme.current
    val feedback = LocalKeyPressFeedback.current
    val shape = kb.cardShape()
    Row(
        modifier
            .fillMaxWidth()
            .padding(horizontal = 6.dp)
            .focusRing(focused, shape)
            .clip(shape)
            .clickable {
                feedback()
                act(WmPassAction.Open(row.id))
            }
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Avatar(row.title, row.kind, size = 34)
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    row.title,
                    color = kb.suggestionText,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                if (row.favourite) {
                    Spacer(Modifier.width(4.dp))
                    Icon(
                        Icons.Filled.Star,
                        contentDescription = stringResource(R.string.ime_wmpass_favourite_desc),
                        tint = FAVOURITE,
                        modifier = Modifier.size(12.dp),
                    )
                }
            }
            if (row.subtitle.isNotEmpty()) {
                Text(row.subtitle, color = kb.secondaryText, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        if (row.kind == "login") {
            QuickTypes(row, act)
        } else {
            Icon(Icons.Outlined.ChevronRight, contentDescription = null, tint = kb.secondaryText.copy(alpha = 0.6f), modifier = Modifier.size(18.dp))
        }
    }
}

/** A login's username, password and code as round buttons that type each one. */
@Composable
private fun QuickTypes(row: VaultWire.Row, act: (WmPassAction) -> Unit) {
    if (row.kind != "login") return
    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        if (row.subtitle.isNotEmpty()) {
            RoundButton(Icons.Outlined.Person, stringResource(R.string.ime_wmpass_type_username), size = 30) { act(WmPassAction.Type(row.id, VaultWire.USERNAME)) }
        }
        if (row.hasPassword) {
            RoundButton(Icons.Outlined.Password, stringResource(R.string.ime_wmpass_type_password), size = 30) { act(WmPassAction.Type(row.id, VaultWire.PASSWORD)) }
        }
        if (row.hasCode) {
            RoundButton(Icons.Outlined.Pin, stringResource(R.string.ime_wmpass_type_code), size = 30) { act(WmPassAction.Type(row.id, VaultWire.CODE)) }
        }
    }
}

/**
 * An item's mark: its first letter on a colour of its own, the same colour
 * every time for the same name, with its kind in a small badge.
 */
@Composable
private fun Avatar(title: String, kind: String, size: Int) {
    val kb = LocalKbTheme.current
    val colour = remember(title, kb.dark) { avatarColour(title, kb.dark) }
    val letter = remember(title) { title.firstOrNull { it.isLetterOrDigit() }?.uppercaseChar() }
    Box(Modifier.size((size + 4).dp)) {
        Box(
            Modifier
                .size(size.dp)
                .clip(RoundedCornerShape((size * 0.3f).dp))
                .background(colour),
            contentAlignment = Alignment.Center,
        ) {
            if (letter != null) {
                Text(letter.toString(), color = Color.White, fontSize = (size * 0.44f).sp, fontWeight = FontWeight.Bold)
            } else {
                Icon(kindIcon(kind), contentDescription = null, tint = Color.White, modifier = Modifier.size((size * 0.5f).dp))
            }
        }
        if (letter != null) {
            Box(
                Modifier
                    .align(Alignment.BottomEnd)
                    .size((size * 0.46f).dp)
                    .clip(CircleShape)
                    .background(kb.board)
                    .padding(1.5.dp)
                    .clip(CircleShape)
                    .background(kb.chip),
                contentAlignment = Alignment.Center,
            ) {
                Icon(kindIcon(kind), contentDescription = null, tint = kb.accent, modifier = Modifier.size((size * 0.28f).dp))
            }
        }
    }
}

/** A steady colour for a name: its hash picks the hue, the theme the lightness. */
private fun avatarColour(title: String, dark: Boolean): Color {
    val hue = abs(title.trim().lowercase().hashCode() % 360).toFloat()
    return Color.hsl(hue, 0.52f, if (dark) 0.40f else 0.50f)
}

private fun initialOf(title: String): Char {
    val c = title.trim().firstOrNull()?.uppercaseChar() ?: return '#'
    return if (c.isLetter()) c else '#'
}

private fun kindIcon(kind: String): ImageVector = when (kind) {
    "login" -> Icons.Outlined.Key
    "card" -> Icons.Outlined.Payments
    "wifi" -> Icons.Outlined.Wifi
    "note" -> Icons.Outlined.StickyNote2
    "identity" -> Icons.Outlined.Badge
    "ssh" -> Icons.Outlined.Terminal
    "api" -> Icons.Outlined.VpnKey
    "database" -> Icons.Outlined.Storage
    "licence" -> Icons.Outlined.VerifiedUser
    "recovery" -> Icons.Outlined.Restore
    "otp" -> Icons.Outlined.Pin
    "document" -> Icons.Outlined.Description
    else -> Icons.Outlined.Lock
}

@Composable
private fun kindName(kind: String): String = stringResource(
    when (kind) {
        "login" -> R.string.ime_wmpass_kind_login
        "card" -> R.string.ime_wmpass_kind_card
        "wifi" -> R.string.ime_wmpass_kind_wifi
        "note" -> R.string.ime_wmpass_kind_note
        "identity" -> R.string.ime_wmpass_kind_identity
        "ssh" -> R.string.ime_wmpass_kind_ssh
        "api" -> R.string.ime_wmpass_kind_api
        "database" -> R.string.ime_wmpass_kind_database
        "licence" -> R.string.ime_wmpass_kind_licence
        "recovery" -> R.string.ime_wmpass_kind_recovery
        "otp" -> R.string.ime_wmpass_kind_otp
        "document" -> R.string.ime_wmpass_kind_document
        else -> R.string.ime_wmpass_kind_other
    },
)

// ---- an item ----

private fun fieldIcon(field: VaultWire.Field): ImageVector = when {
    field.key == VaultWire.USERNAME -> Icons.Outlined.Person
    field.key == VaultWire.PASSWORD -> Icons.Outlined.Password
    field.key == VaultWire.CODE -> Icons.Outlined.Pin
    field.key == VaultWire.NOTES -> Icons.Outlined.Notes
    field.key.startsWith(VaultWire.SITE) -> Icons.Outlined.Link
    field.key.startsWith(VaultWire.CUSTOM) -> Icons.Outlined.Tag
    field.secret -> Icons.Outlined.Key
    else -> Icons.Outlined.Tag
}

/** A field's name: this keyboard's own words for what every item can hold, WM Pass's for its kinds' fields. */
@Composable
private fun labelFor(field: VaultWire.Field): String = when {
    field.key == VaultWire.CODE -> stringResource(R.string.ime_wmpass_code)
    field.key == VaultWire.NOTES -> stringResource(R.string.ime_wmpass_field_notes)
    field.key.startsWith(VaultWire.SITE) -> stringResource(R.string.ime_wmpass_field_website)
    else -> field.label
}

// ---- the generator ----

/**
 * How hard a password is to guess, as four segments and a word. A rough
 * count: the kinds of character in it set the alphabet, repeats count once
 * and a half, and the length does the rest.
 */
internal fun passwordBits(password: String): Int {
    if (password.isEmpty()) return 0
    var pool = 0
    if (password.any { it.isLowerCase() }) pool += 26
    if (password.any { it.isUpperCase() }) pool += 26
    if (password.any { it.isDigit() }) pool += 10
    if (password.any { !it.isLetterOrDigit() && !it.isWhitespace() }) pool += 33
    if (password.any { it.isWhitespace() }) pool += 1
    if (password.any { it.code > 127 && it.isLetter() }) pool += 40
    val distinct = password.toSet().size
    val length = min(password.length, distinct * 3 / 2 + 1)
    return (length * ln(max(pool, 2).toDouble()) / ln(2.0)).roundToInt()
}

internal fun strengthLevel(bits: Int): Int = when {
    bits < 28 -> 0
    bits < 40 -> 1
    bits < 60 -> 2
    bits < 80 -> 3
    else -> 4
}

private val StrengthColours = listOf(Color(0xFFE5484D), Color(0xFFF76B15), Color(0xFFFFC53D), Color(0xFF46A758), Color(0xFF12A594))

@Composable
private fun StrengthBar(password: String) {
    val kb = LocalKbTheme.current
    if (password.isEmpty()) return
    val bits = passwordBits(password)
    val level = strengthLevel(bits)
    val colour = StrengthColours[level]
    val track = kb.divider
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Canvas(Modifier.weight(1f).height(5.dp)) {
            val gap = 4.dp.toPx()
            val w = (size.width - gap * 3) / 4
            for (i in 0 until 4) {
                val on = i < max(level, 1)
                drawRoundRect(
                    if (on) colour else track,
                    topLeft = Offset(i * (w + gap), 0f),
                    size = Size(w, size.height),
                    cornerRadius = CornerRadius(size.height / 2),
                )
            }
        }
        Spacer(Modifier.width(8.dp))
        Text(
            stringResource(
                when (level) {
                    0 -> R.string.ime_wmpass_strength_0
                    1 -> R.string.ime_wmpass_strength_1
                    2 -> R.string.ime_wmpass_strength_2
                    3 -> R.string.ime_wmpass_strength_3
                    else -> R.string.ime_wmpass_strength_4
                },
            ),
            color = colour,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
        )
        Spacer(Modifier.width(6.dp))
        Text(stringResource(R.string.ime_wmpass_strength_bits, bits), color = kb.secondaryText, fontSize = 11.sp, maxLines = 1)
    }
}

// ---- the forms ----

/** Under a form: a password from WM Pass's generator, Show or Hide, Save. */
@Composable
private fun FormChips(ui: WmPassUi, act: (WmPassAction) -> Unit, typing: WmPassTextField? = null) {
    val secretInView = typing == null || typing.secret
    Row(
        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (secretInView) {
            ToolPanelChip(stringResource(R.string.ime_wmpass_generate), icon = null) { act(WmPassAction.Generate) }
            ToolPanelChip(
                stringResource(if (ui.showPassword) R.string.ime_wmpass_hide else R.string.ime_wmpass_show),
                icon = if (ui.showPassword) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
            ) { act(WmPassAction.ToggleShow) }
        }
        if (typing != null) {
            ToolPanelChip(stringResource(R.string.ime_wmpass_save), selected = true, enabled = canSave(ui)) { act(WmPassAction.Save) }
        }
    }
}

/**
 * Under the box while it types. A search shows what it finds; a form shows
 * its other boxes, to jump to, what can be done to this one, and a password's
 * strength as it is typed.
 */
@Composable
private fun TypingBody(entry: WmPassTextEntry, ui: WmPassUi, act: (WmPassAction) -> Unit) {
    if (entry.field == WmPassTextField.SEARCH) {
        if (ui.rows.isEmpty() && ui.query.isNotBlank()) {
            Message(Icons.Outlined.Search, stringResource(R.string.ime_wmpass_no_match, ui.query.trim()))
        } else {
            LazyColumn(Modifier.fillMaxSize()) {
                itemsIndexed(ui.rows, key = { _, row -> row.id }) { _, row -> ItemRow(row, focused = false, modifier = Modifier, act = act) }
            }
        }
        return
    }
    Column(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp)) {
        if (ui.page == WmPassPage.ADD) {
            Row(
                Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                for (field in listOf(WmPassTextField.NAME, WmPassTextField.USERNAME, WmPassTextField.PASSWORD, WmPassTextField.WEBSITE)) {
                    ToolPanelChip(nameOf(field), selected = field == entry.field) { act(WmPassAction.Edit(field)) }
                }
            }
            Spacer(Modifier.height(6.dp))
        }
        if (entry.field.secret && entry.text.isNotEmpty()) {
            StrengthBar(entry.text)
            Spacer(Modifier.height(6.dp))
        }
        FormChips(ui, act, typing = entry.field)
    }
}

/** Whether Save has something to send: any line of a new login, or a new password. */
private fun canSave(ui: WmPassUi): Boolean = !ui.busy && when (ui.page) {
    WmPassPage.ADD -> !ui.draft.blank
    WmPassPage.CHANGE -> ui.newPassword.isNotEmpty()
    else -> false
}

@Composable
private fun nameOf(field: WmPassTextField): String = when (field) {
    WmPassTextField.NAME -> stringResource(R.string.ime_wmpass_field_name)
    WmPassTextField.USERNAME -> stringResource(R.string.ime_wmpass_username)
    WmPassTextField.PASSWORD, WmPassTextField.NEW_PASSWORD -> stringResource(R.string.ime_wmpass_password)
    WmPassTextField.WEBSITE -> stringResource(R.string.ime_wmpass_field_website)
    WmPassTextField.SEARCH -> stringResource(R.string.ime_wmpass_search_hint)
    WmPassTextField.MASTER -> stringResource(R.string.ime_wmpass_master_hint)
}

@Composable
private fun hintFor(field: WmPassTextField): String = when (field) {
    WmPassTextField.SEARCH -> stringResource(R.string.ime_wmpass_search_hint)
    WmPassTextField.NAME -> stringResource(R.string.ime_wmpass_name_hint)
    WmPassTextField.USERNAME -> stringResource(R.string.ime_wmpass_username_hint)
    WmPassTextField.PASSWORD -> stringResource(R.string.ime_wmpass_password)
    WmPassTextField.WEBSITE -> stringResource(R.string.ime_wmpass_website_hint)
    WmPassTextField.NEW_PASSWORD -> stringResource(R.string.ime_wmpass_new_password_hint)
    WmPassTextField.MASTER -> stringResource(R.string.ime_wmpass_master_hint)
}

// ---- parts ----

/** A [RoundButton] at a header's size, with none of the gap the rows' buttons bring. */
@Composable
private fun HeaderButton(icon: ImageVector, label: String, onClick: () -> Unit) =
    RoundButton(icon, label, size = LocalPanelHeader.current.control.value.toInt(), gap = 0.dp, onClick = onClick)

/** An icon button in the chips' look and shape, naming itself on a hold. */
@Composable
private fun RoundButton(icon: ImageVector, label: String, size: Int, gap: Dp = 1.dp, onClick: () -> Unit) {
    val kb = LocalKbTheme.current
    val shape = kb.chipShape()
    val feedback = LocalKeyPressFeedback.current
    val source = remember { MutableInteractionSource() }
    IconHint(label) {
        Box(
            Modifier
                .padding(horizontal = gap)
                .size(size.dp)
                .pressScale(source, kb.motion.any)
                .clip(shape)
                .frostGlass(kb, shape, FrostSurface.CHIPS)
                .background(kb.chip)
                .chipBorder(kb, shape)
                .clickable(interactionSource = source, indication = null) {
                    feedback()
                    onClick()
                }
                .semantics { contentDescription = label },
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = null, tint = kb.chipText, modifier = Modifier.size((size * 0.5f).dp))
        }
    }
}

private val FAVOURITE = Color(0xFFFFB400)

/** A mark, a few words, and the ways forward along the bottom. */
@Composable
private fun Message(icon: ImageVector, words: String, actions: List<KitAction> = emptyList()) {
    val kb = LocalKbTheme.current
    Column(Modifier.fillMaxSize().padding(horizontal = 14.dp, vertical = 10.dp)) {
        Row(Modifier.fillMaxWidth().weight(1f), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(kb.accent.copy(alpha = if (kb.dark) 0.22f else 0.13f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(icon, contentDescription = null, tint = kb.accent, modifier = Modifier.size(22.dp))
            }
            Spacer(Modifier.width(14.dp))
            Text(words, color = kb.suggestionText, fontSize = 13.5.sp, lineHeight = 18.sp, modifier = Modifier.weight(1f))
        }
        if (actions.isNotEmpty()) ActionBar(actions, height = 40.dp)
    }
}

private const val TICK_MS = 1_000L
