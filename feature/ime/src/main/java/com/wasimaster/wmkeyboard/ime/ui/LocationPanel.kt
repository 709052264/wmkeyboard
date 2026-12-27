package com.wasimaster.wmkeyboard.ime.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wasimaster.wmkeyboard.core.icons.IconSlots
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.BookmarkAdd
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.Computer
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.Delete
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.Link
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.LocationOn
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.MoreVert
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.MyLocation
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.OpenInNew
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.PhotoCamera
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.Place
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.Refresh
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.WbSunny
import com.wasimaster.wmkeyboard.core.location.GeoPoint
import com.wasimaster.wmkeyboard.core.location.LocationFix
import com.wasimaster.wmkeyboard.core.location.LocationFormat
import com.wasimaster.wmkeyboard.core.location.LocationFormatter
import com.wasimaster.wmkeyboard.core.location.LocationGrant
import com.wasimaster.wmkeyboard.core.location.LocationPrecision
import com.wasimaster.wmkeyboard.core.location.ParsedLocation
import com.wasimaster.wmkeyboard.core.location.PlusCode
import com.wasimaster.wmkeyboard.core.location.SavedPlace
import com.wasimaster.wmkeyboard.core.settings.LocationSettings
import com.wasimaster.wmkeyboard.core.settings.ToolbarTool
import com.wasimaster.wmkeyboard.core.theme.FrostSurface
import com.wasimaster.wmkeyboard.core.ui.pluralStringResource
import com.wasimaster.wmkeyboard.core.ui.stringResource
import com.wasimaster.wmkeyboard.ime.FocusRegion
import com.wasimaster.wmkeyboard.ime.KeyboardUiState
import com.wasimaster.wmkeyboard.ime.PanelMode
import com.wasimaster.wmkeyboard.ime.R
import com.wasimaster.wmkeyboard.ime.location.AddressState
import com.wasimaster.wmkeyboard.ime.location.FoundOrigin
import com.wasimaster.wmkeyboard.ime.location.FoundPlace
import com.wasimaster.wmkeyboard.ime.location.LocationStatus
import com.wasimaster.wmkeyboard.ime.location.LocationTab
import com.wasimaster.wmkeyboard.ime.location.LocationUi
import com.wasimaster.wmkeyboard.ime.location.currentShare
import com.wasimaster.wmkeyboard.ime.location.formatOr
import com.wasimaster.wmkeyboard.ime.location.precisionOr
import com.wasimaster.wmkeyboard.ime.location.share
import java.util.Date
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import com.wasimaster.wmkeyboard.common.R as CommonR
import com.wasimaster.wmkeyboard.ime.ui.kit.PanelHeaderChips
import com.wasimaster.wmkeyboard.ime.ui.kit.PanelMetrics

/** What the Location panel hands back (#350); one bundle, see [ToolHoldCallbacks]. */
data class LocationCallbacks(
    val state: StateFlow<LocationUi> = MutableStateFlow(LocationUi()),
    val onLocate: () -> Unit = {},
    val onTab: (LocationTab) -> Unit = {},
    val onPrecision: () -> Unit = {},
    val onFormat: (LocationFormat) -> Unit = {},
    /** A held format chip: make it what Insert types from now on. */
    val onFormatDefault: (LocationFormat) -> Unit = {},
    val onInsert: () -> Unit = {},
    val onSave: () -> Unit = {},
    val onOpenMaps: (GeoPoint, String?) -> Unit = { _, _ -> },
    val onUseForWeather: (GeoPoint, String?) -> Unit = { _, _ -> },
    val onPlace: (Long) -> Unit = {},
    val onPlaceMore: (Long) -> Unit = {},
    val onPlaceDelete: (Long) -> Unit = {},
    val onAllowPrecise: () -> Unit = {},
    val onServicesSettings: () -> Unit = {},
    /** "Use my location" on the weather and compass panels. */
    val onUseMyLocationForTools: () -> Unit = {},
    val onOpenSettings: () -> Unit = {},
    /** The camera, with its location stamp on for one photo. */
    val onPhoto: () -> Unit = {},
    /** The camera's stamp or caption, or the compass, wants a reading with this panel closed. */
    val onLocateQuietly: () -> Unit = {},
    /** A place from the Found tab, typed in the picked format. */
    val onInsertPoint: (GeoPoint, String?) -> Unit = { _, _ -> },
    val onSavePoint: (GeoPoint, String?) -> Unit = { _, _ -> },
    /** Points the compass at a place, and opens it. */
    val onCompassTo: (GeoPoint, String?) -> Unit = { _, _ -> },
    val onCompassClear: () -> Unit = {},
    /** Sends a place to the paired KDE Connect computer as a map link. */
    val onSendToComputer: (GeoPoint, String?) -> Unit = { _, _ -> },
    /** The camera's caption: the place as text, before the photo. */
    val onCaption: () -> Unit = {},
    /** The camera read [LocationUi.stampOnce]. */
    val onStampConsumed: () -> Unit = {},
)

@Composable
private fun RowScope.Header(
    ui: LocationUi,
    settings: LocationSettings,
    precision: LocationPrecision,
    callbacks: LocationCallbacks,
) {
    PanelHeaderChips {
        ToolPanelChip(
            stringResource(R.string.ime_location_tab_here),
            selected = ui.tab == LocationTab.HERE,
        ) { callbacks.onTab(LocationTab.HERE) }
        ToolPanelChip(
            if (settings.places.isEmpty()) {
                stringResource(R.string.ime_location_tab_places)
            } else {
                stringResource(R.string.ime_location_tab_places_count, settings.places.size)
            },
            selected = ui.tab == LocationTab.PLACES,
        ) { callbacks.onTab(LocationTab.PLACES) }
        ToolPanelChip(
            if (ui.found.isEmpty()) {
                stringResource(R.string.ime_location_tab_found)
            } else {
                stringResource(R.string.ime_location_tab_found_count, ui.found.size)
            },
            selected = ui.tab == LocationTab.FOUND,
        ) { callbacks.onTab(LocationTab.FOUND) }
        val precisionLabel = stringResource(precision.shortLabelRes)
        val precisionDescription = stringResource(R.string.ime_location_precision_desc, stringResource(precision.labelRes))
        ToolPanelChip(
            precisionLabel,
            selected = precision != LocationPrecision.EXACT,
            modifier = Modifier.semantics { contentDescription = precisionDescription },
        ) { callbacks.onPrecision() }
    }
    ToolCircle(
        slot = IconSlots.forTool(ToolbarTool.SETTINGS),
        description = stringResource(R.string.ime_location_settings_desc),
        active = false,
    ) { callbacks.onOpenSettings() }
}

// ---- Here ----

@Composable
private fun Notice(text: String, action: String, focused: Boolean, onAction: () -> Unit) {
    val kb = LocalKbTheme.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(text, color = kb.secondaryText, fontSize = 13.sp, textAlign = TextAlign.Center)
        Spacer(Modifier.height(10.dp))
        ToolPanelChip(action, selected = true, modifier = Modifier.focusRing(focused, kb.chipShape())) { onAction() }
    }
}

// ---- Places ----

@Composable
private fun PlaceRow(
    place: SavedPlace,
    computer: String?,
    from: GeoPoint?,
    precision: LocationPrecision,
    open: Boolean,
    focused: Boolean,
    callbacks: LocationCallbacks,
) {
    val kb = LocalKbTheme.current
    val shape = kb.cardShape()
    val shared = place.share(precision)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .frostGlass(kb, shape, FrostSurface.CHIPS)
            .background(if (open) kb.chip else kb.chip.copy(alpha = kb.chip.alpha * 0.5f))
            .focusRing(focused, shape),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { callbacks.onPlace(place.id) }
                .padding(start = 10.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Outlined.Place, contentDescription = null, tint = kb.accent, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    place.name,
                    color = kb.suggestionText,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    shared.address ?: LocationFormatter.coordinates(precision.apply(place.point), precision),
                    color = kb.secondaryText,
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (from != null) {
                Spacer(Modifier.width(8.dp))
                Text(LocationFormatter.distance(from.distanceTo(place.point)), color = kb.secondaryText, fontSize = 12.sp, maxLines = 1)
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { callbacks.onPlaceMore(place.id) }
                    .padding(horizontal = 8.dp, vertical = 2.dp),
            ) {
                Icon(
                    Icons.Outlined.MoreVert,
                    contentDescription = stringResource(R.string.ime_location_place_more_desc, place.name),
                    modifier = Modifier.size(18.dp),
                    tint = kb.toolbarIcon,
                )
            }
        }
        if (open) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(start = 36.dp, end = 8.dp, bottom = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                ToolPanelChip(stringResource(R.string.ime_location_map_action)) {
                    callbacks.onOpenMaps(precision.apply(place.point), place.name)
                }
                ToolPanelChip(stringResource(R.string.ime_location_weather_action)) {
                    callbacks.onUseForWeather(place.point, place.name)
                }
                computer?.let { name ->
                    ToolPanelChip(stringResource(R.string.ime_location_send_to_computer_desc, name)) {
                        callbacks.onSendToComputer(place.point, place.name)
                    }
                }
                ToolPanelChip(stringResource(R.string.ime_location_place_delete_action), icon = Icons.Outlined.Delete) {
                    callbacks.onPlaceDelete(place.id)
                }
            }
        }
    }
}

// ---- Found ----

