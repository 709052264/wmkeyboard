package com.wasimaster.wmkeyboard.ime.ui.send

import android.content.Context
import android.icu.text.MeasureFormat
import android.icu.util.Measure
import android.icu.util.MeasureUnit
import android.text.format.Formatter
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import com.wasimaster.wmkeyboard.core.icons.symbols.automirrored.outlined.InsertDriveFile
import com.wasimaster.wmkeyboard.core.icons.symbols.automirrored.outlined.Send
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.Add
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.AudioFile
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.Close
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.Description
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.FolderZip
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.Image
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.Movie
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.PictureAsPdf
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.wasimaster.wmkeyboard.core.send.SendError
import com.wasimaster.wmkeyboard.core.send.SendInstances
import com.wasimaster.wmkeyboard.core.send.SendLink
import com.wasimaster.wmkeyboard.core.theme.FrostSurface
import com.wasimaster.wmkeyboard.core.tools.QrCodeGen
import com.wasimaster.wmkeyboard.core.ui.stringResource
import com.wasimaster.wmkeyboard.ime.R
import com.wasimaster.wmkeyboard.ime.send.SendDraftFile
import com.wasimaster.wmkeyboard.ime.send.SendLinkOffer
import com.wasimaster.wmkeyboard.ime.send.SendNotice
import com.wasimaster.wmkeyboard.ime.ui.KbTheme
import com.wasimaster.wmkeyboard.ime.ui.LocalKbTheme
import com.wasimaster.wmkeyboard.ime.ui.LocalKeyPressFeedback
import com.wasimaster.wmkeyboard.ime.ui.cardShape
import com.wasimaster.wmkeyboard.ime.ui.chipBorder
import com.wasimaster.wmkeyboard.ime.ui.chipShape
import com.wasimaster.wmkeyboard.ime.ui.frostGlass
import com.wasimaster.wmkeyboard.ime.ui.kit.kitSpringGentle
import com.wasimaster.wmkeyboard.ime.ui.kit.popIn
import com.wasimaster.wmkeyboard.ime.ui.kit.pressScale
import java.util.Locale
import kotlin.math.max

// The pieces the Send files panel is built from (#729): file tiles and the
// pile they fan into, the source chips, the dashed trough, the progress ring,
// the QR image, the scrim and notice line, and the strip's "receive this
// link" chip. Everything reads the keyboard theme; nothing here holds state
// of its own beyond an animation.

/** "2 days", "3 hr", "5 min": the largest unit that is not zero, short form. */
internal fun durationText(seconds: Long): String {
    val format = MeasureFormat.getInstance(Locale.getDefault(), MeasureFormat.FormatWidth.SHORT)
    val (value, unit) = when {
        seconds >= 2 * 86_400 -> seconds / 86_400 to MeasureUnit.DAY
        seconds >= 3_600 -> seconds / 3_600 to MeasureUnit.HOUR
        seconds >= 60 -> seconds / 60 to MeasureUnit.MINUTE
        else -> seconds.coerceAtLeast(0) to MeasureUnit.SECOND
    }
    return format.format(Measure(value, unit))
}

/** The host shown for an instance or a link. */
internal fun hostText(base: String): String = SendInstances.displayHost(base)

internal fun errorText(error: SendError): Int = when (error) {
    SendError.OFFLINE -> R.string.ime_send_error_offline
    SendError.TOO_BIG -> R.string.ime_send_error_too_big
    SendError.BAD_LIMITS -> R.string.ime_send_error_bad_limits
    SendError.UNAUTHORIZED -> R.string.ime_send_error_unauthorized
    SendError.NOT_FOUND -> R.string.ime_send_error_not_found
    SendError.SERVER -> R.string.ime_send_error_server
    SendError.CANCELLED -> R.string.ime_send_error_cancelled
    SendError.WRONG_KEY -> R.string.ime_send_error_wrong_key
    SendError.WRONG_PASSWORD -> R.string.ime_send_error_wrong_password
    SendError.CORRUPT -> R.string.ime_send_error_corrupt
    SendError.BAD_LINK -> R.string.ime_send_error_bad_link
    SendError.UNREADABLE -> R.string.ime_send_error_unreadable
}

/** Which glyph stands for a file of [type]. */
internal fun fileIcon(type: String, name: String = ""): ImageVector = when {
    type.startsWith("image/") -> Icons.Outlined.Image
    type.startsWith("video/") -> Icons.Outlined.Movie
    type.startsWith("audio/") -> Icons.Outlined.AudioFile
    type == "application/pdf" || name.endsWith(".pdf", true) -> Icons.Outlined.PictureAsPdf
    type.contains("zip") || type.contains("compressed") || type.contains("tar") || name.endsWith(".zip", true) -> Icons.Outlined.FolderZip
    type.startsWith("text/") || type.contains("json") || type.contains("xml") -> Icons.Outlined.Description
    else -> Icons.AutoMirrored.Outlined.InsertDriveFile
}

/** A place to add from: a small accent "+" and the name, on one compact chip. */
@Composable
internal fun SourceChip(label: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val kb = LocalKbTheme.current
    val feedback = LocalKeyPressFeedback.current
    val shape = kb.chipShape()
    val source = remember { MutableInteractionSource() }
    Row(
        modifier
            .height(SOURCE_CHIP_HEIGHT)
            .pressScale(source, kb.motion.any)
            .clip(shape)
            .frostGlass(kb, shape, FrostSurface.CHIPS)
            .background(kb.chip)
            .chipBorder(kb, shape)
            .clickable(interactionSource = source, indication = null) {
                feedback()
                onClick()
            }
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        Icon(Icons.Outlined.Add, contentDescription = null, tint = kb.accent, modifier = Modifier.size(14.dp))
        Spacer(Modifier.width(3.dp))
        Text(label, color = kb.chipText, fontSize = 11.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/**
 * The strip's chip for a Send link that just reached the clipboard (#729):
 * the tool's icon, "Receive the file", the instance it is on, and a ✕. The
 * face opens the panel on receiving it. Drawn like the smart chips (an
 * accent fill), since it is an answer to something the user just did.
 */
@Composable
internal fun SendLinkOfferChip(
    offer: SendLinkOffer,
    reduceMotion: Boolean,
    onOpen: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val kb = LocalKbTheme.current
    val feedback = LocalKeyPressFeedback.current
    val appear = remember(offer.url) { Animatable(if (reduceMotion) 1f else 0.92f) }
    LaunchedEffect(offer.url) {
        if (!reduceMotion) appear.animateTo(1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy))
    }
    val tint = kb.accent
    val fill = tint.copy(alpha = if (kb.dark) 0.20f else 0.11f)
    val shape = kb.chipShape()
    val host = SendLink.parse(offer.url)?.let { hostText(it.base) }.orEmpty()
    Row(
        modifier = modifier
            .fillMaxHeight()
            .padding(vertical = 5.dp)
            .graphicsLayer {
                scaleX = appear.value
                scaleY = appear.value
                alpha = appear.value
            }
            .clip(shape)
            .background(fill)
            .chipBorder(kb, shape),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            Modifier
                .fillMaxHeight()
                .clickable {
                    feedback()
                    onOpen()
                }
                .padding(start = 6.dp, end = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Box(
                Modifier.size(22.dp).clip(CircleShape).background(tint.copy(alpha = 0.22f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.AutoMirrored.Outlined.Send, contentDescription = null, tint = tint, modifier = Modifier.size(13.dp))
            }
            Text(
                stringResource(R.string.ime_send_offer_chip),
                color = tint,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
            )
            if (host.isNotEmpty()) {
                Text(
                    stringResource(R.string.ime_send_offer_from, host),
                    color = kb.suggestionText.copy(alpha = 0.6f),
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.widthIn(max = 120.dp),
                )
            }
        }
        Box(
            Modifier
                .fillMaxHeight()
                .clip(CircleShape)
                .clickable {
                    feedback()
                    onDismiss()
                }
                .padding(horizontal = 8.dp),
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Outlined.Close, contentDescription = stringResource(R.string.ime_send_offer_dismiss), tint = tint.copy(alpha = 0.8f), modifier = Modifier.size(14.dp))
        }
    }
}

internal fun KbTheme.dimmed(color: Color): Color = color.copy(alpha = color.alpha * 0.5f)

internal val ConnectedGreen = Color(0xFF43A047)
internal val SOURCE_CHIP_HEIGHT = 30.dp

private const val QR_MAX_CHARS = 2000
