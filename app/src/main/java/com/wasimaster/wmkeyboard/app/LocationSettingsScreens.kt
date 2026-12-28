package com.wasimaster.wmkeyboard.app

import com.wasimaster.wmkeyboard.core.netlog.OfflineBuild
import android.content.Intent
import android.provider.Settings
import com.wasimaster.wmkeyboard.core.ui.stringResource
import com.wasimaster.wmkeyboard.core.util.safeString
import com.wasimaster.wmkeyboard.core.util.AppToast as Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import androidx.core.net.toUri
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.wasimaster.wmkeyboard.R
import com.wasimaster.wmkeyboard.core.endpoints.ServiceEndpoint
import com.wasimaster.wmkeyboard.core.icons.symbols.outlined.MyLocation
import com.wasimaster.wmkeyboard.core.location.GeoPoint
import com.wasimaster.wmkeyboard.core.location.LocationAccess
import com.wasimaster.wmkeyboard.core.location.LocationFixer
import com.wasimaster.wmkeyboard.core.location.LocationFormat
import com.wasimaster.wmkeyboard.core.location.LocationFormatter
import com.wasimaster.wmkeyboard.core.location.LocationGrant
import com.wasimaster.wmkeyboard.core.location.LocationPrecision
import com.wasimaster.wmkeyboard.core.location.LocationShare
import com.wasimaster.wmkeyboard.core.location.MapLink
import com.wasimaster.wmkeyboard.core.location.ReverseGeocoder
import com.wasimaster.wmkeyboard.core.location.SavedPlace
import com.wasimaster.wmkeyboard.core.location.SavedPlaces
import com.wasimaster.wmkeyboard.core.settings.SettingsDefaults
import com.wasimaster.wmkeyboard.core.settings.SettingsRepository
import com.wasimaster.wmkeyboard.core.tools.GeoPlace
import com.wasimaster.wmkeyboard.core.tools.WeatherClient
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.lastOrNull
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.wasimaster.wmkeyboard.common.R as CommonR

/** What "Use my location" is doing right now, for the button that starts it. */
internal class UseMyLocation(val start: () -> Unit, val busy: Boolean)

/**
 * "Use my location" in the settings app: the disclosure and Android's dialog
 * if needed, then one reading, then [onResult] with the point and, when
 * [lookupNames] is on, the city's name.
 */
@Composable
internal fun rememberUseMyLocation(
    lookupNames: Boolean,
    onResult: (GeoPoint, String?) -> Unit,
): UseMyLocation {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var busy by remember { mutableStateOf(false) }
    val failed = stringResource(R.string.location_use_mine_failed_toast)

    fun read() {
        if (busy) return
        busy = true
        scope.launch {
            val fixer = LocationFixer(context)
            val fix = runCatching { fixer.lastKnown(USE_MINE_MAX_AGE_MS) }.getOrNull() ?: try {
                fixer.fixes(goodEnoughM = USE_MINE_GOOD_ENOUGH_M).lastOrNull()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                null
            }
            if (fix == null) {
                busy = false
                Toast.makeText(context, failed, Toast.LENGTH_SHORT).show()
                return@launch
            }
            val name = if (lookupNames) {
                val city = LocationPrecision.CITY
                withContext(Dispatchers.IO) {
                    runCatching {
                        ReverseGeocoder.lookup(city.apply(fix.point), city, context.resources.configuration.locales[0].language)
                    }.getOrNull()
                }?.substringBefore(',')?.trim()
            } else {
                null
            }
            busy = false
            onResult(fix.point, name)
        }
    }

    val request = rememberDisclosedPermissionRequest(PermissionDisclosures.LOCATION) { read() }
    return UseMyLocation(
        start = {
            when {
                !LocationAccess.declared(context) -> Unit
                LocationAccess.grant(context) == LocationGrant.NONE -> request()
                !LocationAccess.servicesOn(context) -> runCatching {
                    context.startActivity(LocationAccess.servicesSettingsIntent())
                }
                else -> read()
            }
        },
        busy = busy,
    )
}

private const val USE_MINE_MAX_AGE_MS = 30 * 60_000L
private const val USE_MINE_GOOD_ENOUGH_M = 500f

/**
 * A place, by search, by "Use my location", or by typed coordinates. One
 * dialog for the weather location and the Location tool's saved places, so
 * they are found the same way.
 */
@Composable
internal fun PlaceEditorDialog(
    title: String,
    initialName: String,
    initialPoint: GeoPoint?,
    lookupNames: Boolean,
    onSave: (name: String, point: GeoPoint) -> Unit,
    onDismiss: () -> Unit,
    clearLabel: String? = null,
    onClear: (() -> Unit)? = null,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var place by remember { mutableStateOf(initialName) }
    var lat by remember { mutableStateOf(initialPoint?.latitude?.toString().orEmpty()) }
    var lon by remember { mutableStateOf(initialPoint?.longitude?.toString().orEmpty()) }
    var query by remember { mutableStateOf("") }
    var results by remember { mutableStateOf<List<GeoPlace>>(emptyList()) }
    var searching by remember { mutableStateOf(false) }
    var searchFailed by remember { mutableStateOf(false) }
    val parsedLat = lat.trim().toDoubleOrNull()?.takeIf { it in -90.0..90.0 }
    val parsedLon = lon.trim().toDoubleOrNull()?.takeIf { it in -180.0..180.0 }
    val declared = remember { LocationAccess.declared(context) }
    val useMine = rememberUseMyLocation(lookupNames) { point, name ->
        lat = point.latitude.toString()
        lon = point.longitude.toString()
        if (place.isBlank() && name != null) place = name
    }

    fun search() {
        if (query.isBlank() || searching) return
        searching = true
        searchFailed = false
        scope.launch {
            val found = withContext(Dispatchers.IO) {
                runCatching { WeatherClient.geocode(query) }.getOrNull()
            }
            searching = false
            if (found == null) {
                searchFailed = true
            } else {
                results = found
                searchFailed = found.isEmpty()
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        // Typing moves the dialog around the keyboard, so a tap can land on
        // the scrim where it just was and throw the half-typed place away.
        properties = DialogProperties(dismissOnClickOutside = false),
        title = { Text(title) },
        text = {
            val unknownRegion = stringResource(R.string.privacy_weather_region_unknown)
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                if (declared) {
                    OutlinedButton(
                        onClick = useMine.start,
                        enabled = !useMine.busy,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        if (useMine.busy) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                        } else {
                            Icon(Icons.Outlined.MyLocation, contentDescription = null, modifier = Modifier.size(18.dp))
                        }
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.location_use_mine_action))
                    }
                    Spacer(Modifier.height(8.dp))
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it },
                        label = { Text(stringResource(R.string.privacy_weather_search_hint)) },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(Modifier.width(8.dp))
                    Button(onClick = { search() }, enabled = query.isNotBlank() && !searching) {
                        Text(if (searching) "…" else stringResource(CommonR.string.common_search))
                    }
                }
                if (searchFailed) {
                    Text(
                        if (results.isEmpty() && !searching) {
                            stringResource(R.string.privacy_weather_no_matches_error)
                        } else {
                            stringResource(R.string.privacy_weather_search_error)
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                }
                for (result in results) {
                    ListItem(
                        headlineContent = { Text(result.name) },
                        supportingContent = {
                            Text(
                                stringResource(
                                    R.string.privacy_weather_result_summary,
                                    result.region.ifBlank { unknownRegion },
                                    result.latitude,
                                    result.longitude,
                                ),
                            )
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                place = result.name
                                lat = result.latitude.toString()
                                lon = result.longitude.toString()
                                results = emptyList()
                            },
                    )
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    stringResource(R.string.privacy_weather_manual_info),
                    style = MaterialTheme.typography.bodySmall,
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = place,
                    onValueChange = { place = it },
                    label = { Text(stringResource(R.string.privacy_weather_name_hint)) },
                    singleLine = true,
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = lat,
                    onValueChange = { lat = it },
                    label = { Text(stringResource(R.string.privacy_weather_latitude_hint)) },
                    singleLine = true,
                    isError = lat.isNotBlank() && parsedLat == null,
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = lon,
                    onValueChange = { lon = it },
                    label = { Text(stringResource(R.string.privacy_weather_longitude_hint)) },
                    singleLine = true,
                    isError = lon.isNotBlank() && parsedLon == null,
                )
            }
        },
        confirmButton = {
            TextButton(
                enabled = parsedLat != null && parsedLon != null,
                onClick = {
                    if (parsedLat != null && parsedLon != null) onSave(place.trim(), GeoPoint(parsedLat, parsedLon))
                },
            ) { Text(stringResource(CommonR.string.common_save)) }
        },
        dismissButton = {
            Row {
                if (onClear != null) {
                    TextButton(onClick = onClear) {
                        Text(clearLabel ?: stringResource(CommonR.string.common_clear))
                    }
                }
                TextButton(onClick = onDismiss) {
                    Text(stringResource(CommonR.string.common_cancel))
                }
            }
        },
    )
}
