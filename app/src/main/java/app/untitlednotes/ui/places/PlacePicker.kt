package app.untitlednotes.ui.places

import kotlinx.serialization.builtins.nullable
import app.untitlednotes.ui.components.jsonSaver
import app.untitlednotes.data.AppJson
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import io.github.untitledapps.kit.settings.shrinkToFit
import io.github.untitledapps.kit.settings.HelpTitle
import androidx.compose.ui.semantics.stateDescription

import androidx.compose.ui.semantics.semantics

import androidx.compose.foundation.layout.FlowRow

import androidx.compose.ui.semantics.Role

import androidx.compose.foundation.selection.toggleable

import androidx.compose.ui.graphics.toArgb

import androidx.compose.material3.ButtonDefaults
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.platform.LocalResources

import androidx.compose.foundation.layout.height

import androidx.compose.ui.text.style.TextAlign

import androidx.compose.ui.geometry.isSpecified

import androidx.compose.ui.unit.IntOffset

import androidx.compose.foundation.layout.asPaddingValues

import androidx.compose.foundation.layout.statusBars

import androidx.compose.foundation.layout.WindowInsets

import androidx.compose.ui.platform.LocalDensity




import androidx.compose.ui.platform.LocalConfiguration

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.Place
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Work
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import app.untitlednotes.R
import app.untitlednotes.data.AppStore
import app.untitlednotes.data.PlaceKind
import app.untitlednotes.data.PlaceReminder
import app.untitlednotes.data.PlaceTrigger
import app.untitlednotes.data.SavedPlace
import app.untitlednotes.system.Geofences
import app.untitlednotes.system.Here
import app.untitlednotes.system.PlaceSearch
import io.github.untitledapps.kit.components.rememberHaptics
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.maplibre.android.MapLibre
import org.maplibre.android.camera.CameraUpdateFactory
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.MapView
import org.maplibre.android.maps.Style
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.roundToInt

/**
 * Picks the place of a location reminder: a map in the app's colors, a search (Photon), the
 * saved places, "I'm here". The point is always the center of the map, under the pin: the map
 * moves, not the pin. Then the radius, arriving or leaving, once or at every visit.
 *
 * [onSet] gets the reminder (null when removed). Asking for the location permissions happens
 * here, the moment a reminder is set.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun PlacePicker(
    store: AppStore,
    initial: PlaceReminder?,
    onDismiss: () -> Unit,
    /** Stores: "at every visit" is the usual choice. */
    everyVisitByDefault: Boolean = false,
    onSet: (PlaceReminder?) -> Unit,
) {
    val context = LocalContext.current
    val haptic = rememberHaptics()
    val scope = rememberCoroutineScope()
    val resources = LocalResources.current
    val mapOk = GlSupport.es3
    val colors = MaterialTheme.colorScheme

    var map by remember { mutableStateOf<MapLibreMap?>(null) }
    var center by rememberSaveable { mutableStateOf(initial?.let { LatLng(it.lat, it.lon) }) }
    var radius by rememberSaveable { mutableFloatStateOf((initial?.radius ?: PlaceReminder.DEFAULT_RADIUS).toFloat()) }
    var radiusPx by remember { mutableFloatStateOf(0f) }
    // Where the camera's center is on screen: under the search bar, not behind it.
    var centerPx by remember { mutableStateOf(Offset.Unspecified) }
    var topPadPx by remember { mutableFloatStateOf(0f) }
    var name by rememberSaveable { mutableStateOf(initial?.name.orEmpty()) }
    // Typed or picked by hand: the name no longer follows the map.
    var nameFixed by rememberSaveable { mutableStateOf(initial != null) }
    var trigger by rememberSaveable { mutableStateOf(initial?.trigger ?: PlaceTrigger.Arrive) }
    var everyVisit by rememberSaveable { mutableStateOf(initial?.everyVisit ?: everyVisitByDefault) }
    var placeId by rememberSaveable { mutableStateOf(initial?.placeId) }
    var savePlace by rememberSaveable { mutableStateOf(false) }
    var saveKind by rememberSaveable { mutableStateOf(PlaceKind.Other) }

    var query by rememberSaveable { mutableStateOf("") }
    var results by remember { mutableStateOf(emptyList<PlaceSearch.Result>()) }
    var searched by remember { mutableStateOf(false) }
    var locating by remember { mutableStateOf(false) }
    var noFix by remember { mutableStateOf(false) }
    var editing by rememberSaveable(stateSaver = jsonSaver(SavedPlace.serializer().nullable)) { mutableStateOf<SavedPlace?>(null) }
    var askBackground by rememberSaveable { mutableStateOf(false) }
    // Kept while Android's own settings are open for the background permission.
    var pendingSet by rememberSaveable(stateSaver = ReminderSaver) { mutableStateOf<PlaceReminder?>(null) }

    var mapSize by remember { mutableStateOf(androidx.compose.ui.unit.IntSize.Zero) }
    val density = androidx.compose.ui.platform.LocalDensity.current.density

    // The zoom where the circle takes about two thirds of the map's width (MapLibre: 512 px tiles).
    fun fitZoom(lat: Double): Double {
        val side = minOf(mapSize.width.toFloat(), mapSize.height - topPadPx).takeIf { it > 0 }?.div(density) ?: 360f
        return kotlin.math.log2(78_271.517 * cos(Math.toRadians(lat)) * side * 0.33 / radius).coerceIn(10.0, 18.0)
    }

    var naming by remember { mutableStateOf<Job?>(null) }
    fun nameAt(lat: Double, lon: Double) {
        if (nameFixed) return
        naming?.cancel()
        naming = scope.launch {
            delay(400)
            PlaceSearch.reverse(lat, lon)?.let { if (!nameFixed) name = it.name }
        }
    }

    fun moveTo(lat: Double, lon: Double, @Suppress("UNUSED_PARAMETER") zoom: Double? = null) {
        val m = map ?: run { center = LatLng(lat, lon); if (!mapOk) nameAt(lat, lon); return }
        m.animateCamera(CameraUpdateFactory.newLatLngZoom(LatLng(lat, lon), fitZoom(lat)), 500)
    }

    // The circle on screen: the radius in meters, at the map's scale.
    fun measure() {
        val m = map ?: return
        val c = m.cameraPosition.target ?: return
        val east = LatLng(c.latitude, c.longitude + radius / (111_320.0 * cos(Math.toRadians(c.latitude))))
        val a = m.projection.toScreenLocation(c)
        val b = m.projection.toScreenLocation(east)
        radiusPx = hypot((b.x - a.x).toDouble(), (b.y - a.y).toDouble()).toFloat()
        centerPx = Offset(a.x, a.y)
    }

    // Naming the point under the pin, once the map rests (unless named by hand).
    fun nameCenter() {
        if (nameFixed) return
        val m = map ?: return
        // Zoomed out, the point is a region, not a place.
        if (m.cameraPosition.zoom < 13) { name = ""; return }
        val c = m.cameraPosition.target ?: return
        nameAt(c.latitude, c.longitude)
    }


    // Search as you type: after a short pause, from 3 letters, nearby first.
    LaunchedEffect(query) {
        if (query.trim().length < 3) { results = emptyList(); searched = false; return@LaunchedEffect }
        delay(350)
        val c = map?.cameraPosition?.target ?: center
        results = PlaceSearch.search(query, c?.latitude, c?.longitude)
        searched = true
    }

    val askForeground = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { granted ->
        if (granted.values.any { it }) {
            locating = true
            scope.launch {
                val here = Here.locate(context)
                locating = false
                if (here != null) moveTo(here.latitude, here.longitude, 16.0) else noFix = true
            }
        }
    }
    val locationPermissions = arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)

    fun locate() {
        haptic(HapticFeedbackType.ContextClick)
        if (!Geofences.canWatch(context)) { askForeground.launch(locationPermissions); return }
        locating = true
        scope.launch {
            val here = Here.locate(context)
            locating = false
            if (here != null) {
                moveTo(here.latitude, here.longitude, 16.0)
                placeId = null
                nameFixed = false
            } else noFix = true
        }
    }

    // No map: start from where the phone is, as the map would.
    LaunchedEffect(Unit) {
        if (!mapOk && center == null) {
            Here.last(context)?.let { moveTo(it.latitude, it.longitude) } ?: run { if (Geofences.canWatch(context)) locate() }
        }
    }

    // Setting the reminder: location first ("while using"), then the background, with a word.
    val askBackgroundLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        pendingSet?.let(onSet); pendingSet = null
    }
    val askForSet = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        val r = pendingSet ?: return@rememberLauncherForActivityResult
        if (Geofences.canWatch(context) && !Geofences.canWatchInBackground(context)) askBackground = true
        else { onSet(r); pendingSet = null }
    }

    fun confirm() {
        val c = map?.cameraPosition?.target ?: center ?: return
        haptic(HapticFeedbackType.Confirm)
        val label = name.trim().ifBlank { resources.getString(R.string.place_pinned) }
        val r = radius.roundToInt()
        val id = if (savePlace) store.savePlace(SavedPlace(placeId ?: 0, label, c.latitude, c.longitude, r, saveKind)) else placeId
        val reminder = PlaceReminder(label, c.latitude, c.longitude, r, trigger, everyVisit, id)
        when {
            !Geofences.canWatch(context) -> { pendingSet = reminder; askForSet.launch(locationPermissions) }
            !Geofences.canWatchInBackground(context) -> { pendingSet = reminder; askBackground = true }
            else -> onSet(reminder)
        }
    }

    if (askBackground) {
        AlertDialog(
            onDismissRequest = { askBackground = false; pendingSet?.let(onSet); pendingSet = null },
            icon = { Icon(Icons.Outlined.Place, null) },
            title = { Text(stringResource(R.string.place_background_title)) },
            text = { Text(stringResource(R.string.place_background_text)) },
            confirmButton = {
                Button(onClick = {
                    askBackground = false
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) askBackgroundLauncher.launch(Manifest.permission.ACCESS_BACKGROUND_LOCATION)
                    else { pendingSet?.let(onSet); pendingSet = null }
                }) { Text(stringResource(R.string.place_background_go)) }
            },
            dismissButton = { TextButton(onClick = { askBackground = false; pendingSet?.let(onSet); pendingSet = null }) { Text(stringResource(R.string.not_now)) } },
        )
    }

    var deleting by rememberSaveable(stateSaver = jsonSaver(SavedPlace.serializer().nullable)) { mutableStateOf<SavedPlace?>(null) }
    editing?.let { p ->
        var newName by rememberSaveable(p.id) { mutableStateOf(p.name) }
        AlertDialog(
            onDismissRequest = { editing = null },
            title = { Text(stringResource(R.string.place_edit)) },
            text = { OutlinedTextField(newName, { newName = it }, singleLine = true, label = { Text(stringResource(R.string.place_name)) }) },
            confirmButton = {
                Button(onClick = { store.savePlace(p.copy(name = newName.trim().ifBlank { p.name })); editing = null }) { Text(stringResource(R.string.save)) }
            },
            dismissButton = {
                TextButton(onClick = {
                    // Still used somewhere: ask what becomes of those reminders.
                    if (store.placeUses(p.id) > 0) deleting = p
                    else store.deletePlace(p.id)
                    if (placeId == p.id) placeId = null
                    editing = null
                }) { Text(stringResource(R.string.place_delete), color = colors.error) }
            },
        )
    }

    deleting?.let { p ->
        val uses = remember(p.id) { store.placeUses(p.id) }
        AlertDialog(
            onDismissRequest = { deleting = null },
            icon = { Icon(Icons.Outlined.Place, null) },
            title = { Text(stringResource(R.string.place_delete_title, p.name)) },
            text = { Text(pluralStringResource(R.plurals.place_delete_uses, uses, uses)) },
            confirmButton = {
                Button(
                    onClick = { store.deletePlace(p.id, removeReminders = true); deleting = null },
                    colors = ButtonDefaults.buttonColors(containerColor = colors.error, contentColor = colors.onError),
                ) { Text(stringResource(R.string.place_delete_reminders)) }
            },
            dismissButton = {
                TextButton(onClick = { store.deletePlace(p.id); deleting = null }) { Text(stringResource(R.string.place_keep_reminders)) }
            },
        )
    }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        Surface(Modifier.fillMaxSize(), color = colors.surface) {
          // The map above, the reminder's settings below: the pin is the center of what is seen.
          Column(Modifier.fillMaxSize().imePadding()) {
            Box(Modifier.fillMaxWidth().weight(1f)) {
                // The map, under everything.
                Box(Modifier.fillMaxSize().onSizeChanged { mapSize = it }) {
                  if (!mapOk) NoMap(center != null)
                  else {
                    MapLibreView(
                        style = remember(colors) { mapStyle(colors) },
                        onReady = { m ->
                            map = m
                            m.uiSettings.isLogoEnabled = false
                            // Without the logo, the (i) keeps the logo's room on its left: back to the corner,
                            // level with the "I'm here" button on the other side.
                            val dp = context.resources.displayMetrics.density
                            m.uiSettings.attributionGravity = android.view.Gravity.BOTTOM or android.view.Gravity.START
                            m.uiSettings.setAttributionMargins((16 * dp).toInt(), 0, 0, (24 * dp).toInt())
                            // The map is drawn in the theme's colors: the (i) takes their ink.
                            m.uiSettings.setAttributionTintColor(colors.onSurfaceVariant.toArgb())
                            m.uiSettings.isRotateGesturesEnabled = false
                            m.uiSettings.isTiltGesturesEnabled = false
                            m.uiSettings.isCompassEnabled = false
                            val start = center ?: Here.last(context)?.let { LatLng(it.latitude, it.longitude) }
                            if (start != null) m.moveCamera(CameraUpdateFactory.newLatLngZoom(start, fitZoom(start.latitude)))
                            else m.moveCamera(CameraUpdateFactory.newLatLngZoom(LatLng(46.0, 2.0), 3.0))
                            m.addOnCameraMoveListener { measure() }
                            m.addOnCameraIdleListener { measure(); center = m.cameraPosition.target; nameCenter() }
                            m.addOnMapLongClickListener { p ->
                                haptic(HapticFeedbackType.LongPress)
                                placeId = null; nameFixed = false
                                moveTo(p.latitude, p.longitude); true
                            }
                            measure()
                            if (start == null && Geofences.canWatch(context)) locate()
                        },
                    )
                    // The map's center sits in the part left free by the search bar.
                    val topPad = with(LocalDensity.current) {
                        (WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + 76.dp + if (store.places.isNotEmpty()) 48.dp else 0.dp).toPx()
                    }
                    LaunchedEffect(map, topPad) {
                        topPadPx = topPad
                        map?.let { it.moveCamera(CameraUpdateFactory.paddingTo(0.0, topPad.toDouble(), 0.0, 0.0)); measure() }
                    }
                    // The circle and the pin, always at the camera's center.
                    Canvas(Modifier.fillMaxSize()) {
                        val at = if (centerPx.isSpecified) centerPx else Offset(size.width / 2, size.height / 2)
                        if (radiusPx > 0f) {
                            drawCircle(colors.primary.copy(alpha = 0.16f), radiusPx, center = at)
                            drawCircle(colors.primary, radiusPx, center = at, style = Stroke(2.dp.toPx()))
                        }
                    }
                    if (centerPx.isSpecified) Icon(
                        Icons.Rounded.LocationOn, null, tint = colors.primary,
                        modifier = Modifier
                            .offset { IntOffset((centerPx.x - 20.dp.toPx()).roundToInt(), (centerPx.y - 38.dp.toPx()).roundToInt()) }
                            .size(40.dp),
                    )
                  }
                }

                // On top: search and saved places.
                Column(Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 12.dp, vertical = 8.dp)) {
                    Surface(shape = RoundedCornerShape(28.dp), color = colors.surfaceContainerHigh, shadowElevation = 3.dp) {
                        Row(Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = onDismiss) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(R.string.cancel)) }
                            BasicTextField(
                                query, { query = it },
                                singleLine = true,
                                textStyle = MaterialTheme.typography.bodyLarge.copy(color = colors.onSurface),
                                cursorBrush = androidx.compose.ui.graphics.SolidColor(colors.primary),
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                                keyboardActions = KeyboardActions(onSearch = { results.firstOrNull()?.let { r -> query = ""; results = emptyList(); name = r.name; nameFixed = true; placeId = null; moveTo(r.lat, r.lon, 16.0) } }),
                                modifier = Modifier.weight(1f),
                                decorationBox = { inner ->
                                    if (query.isEmpty()) Text(stringResource(R.string.place_search), style = MaterialTheme.typography.bodyLarge, color = colors.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    inner()
                                },
                            )
                            if (query.isNotEmpty()) IconButton(onClick = { query = "" }) { Icon(Icons.Rounded.Close, stringResource(R.string.cancel)) }
                            else Icon(Icons.Rounded.Search, null, Modifier.padding(end = 12.dp), tint = colors.onSurfaceVariant)
                        }
                    }
                    AnimatedVisibility(query.trim().length >= 3 && (results.isNotEmpty() || searched)) {
                        Surface(Modifier.padding(top = 8.dp), shape = RoundedCornerShape(24.dp), color = colors.surfaceContainerHigh, shadowElevation = 3.dp) {
                            Column(Modifier.heightIn(max = 320.dp).verticalScroll(rememberScrollState()).padding(vertical = 8.dp)) {
                                if (results.isEmpty()) Text(stringResource(R.string.place_no_result), Modifier.padding(horizontal = 20.dp, vertical = 12.dp), color = colors.onSurfaceVariant)
                                results.forEach { r ->
                                    Row(
                                        Modifier.fillMaxWidth().clickable {
                                            query = ""; results = emptyList()
                                            name = r.name; nameFixed = true; placeId = null
                                            moveTo(r.lat, r.lon, 16.0)
                                        }.padding(horizontal = 20.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Icon(Icons.Outlined.Place, null, Modifier.size(20.dp), tint = colors.primary)
                                        Column(Modifier.padding(start = 14.dp)) {
                                            Text(r.name, style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            if (r.detail.isNotBlank()) Text(r.detail, style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        }
                                    }
                                }
                            }
                        }
                    }
                    if (store.places.isNotEmpty() && query.isEmpty()) {
                        Row(Modifier.padding(top = 8.dp).horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            store.places.forEach { p ->
                                val selected = placeId == p.id
                                Surface(
                                    shape = CircleShape,
                                    color = if (selected) colors.primary else colors.surfaceContainerHigh,
                                    contentColor = if (selected) colors.onPrimary else colors.onSurface,
                                    shadowElevation = 2.dp,
                                    modifier = Modifier.clip(CircleShape).combinedClickable(
                                        onClick = {
                                            haptic(HapticFeedbackType.ContextClick)
                                            placeId = p.id; name = p.name; nameFixed = true; radius = p.radius.toFloat()
                                            moveTo(p.lat, p.lon, 16.0)
                                        },
                                        onLongClickLabel = stringResource(R.string.place_edit),
                                        onLongClick = { haptic(HapticFeedbackType.LongPress); editing = p },
                                    ),
                                ) {
                                    Row(Modifier.padding(horizontal = 14.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Icon(p.kind.icon(), null, Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text(p.name, style = MaterialTheme.typography.labelLarge)
                                    }
                                }
                            }
                        }
                    }
                }

                // "I'm here", at the bottom of the map.
                Column(Modifier.align(Alignment.BottomCenter).fillMaxWidth()) {
                    Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                        if (noFix) {
                            Surface(shape = CircleShape, color = colors.inverseSurface, contentColor = colors.inverseOnSurface, modifier = Modifier.weight(1f)) {
                                Text(stringResource(R.string.place_no_fix), Modifier.padding(horizontal = 16.dp, vertical = 10.dp), style = MaterialTheme.typography.bodyMedium)
                            }
                            LaunchedEffect(Unit) { delay(3_000); noFix = false }
                        } else Spacer(Modifier.weight(1f))
                        Spacer(Modifier.width(12.dp))
                        SmallFloatingActionButton(onClick = ::locate, containerColor = colors.primaryContainer, contentColor = colors.onPrimaryContainer) {
                            Icon(Icons.Rounded.MyLocation, stringResource(if (locating) R.string.place_locating else R.string.place_here))
                        }
                    }
                }
            }
                    Surface(shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp), color = colors.surfaceContainerLow, shadowElevation = 6.dp, modifier = Modifier.heightIn(max = minOf(460, (LocalConfiguration.current.screenHeightDp * (if (LocalConfiguration.current.screenHeightDp < 640) 0.62f else 0.55f)).toInt()).dp)) {
                        val roomy = LocalConfiguration.current.screenWidthDp >= 400
                        // The settings scroll; the buttons stay in sight below them.
                        Column(Modifier.fillMaxWidth().navigationBarsPadding().padding(bottom = 12.dp)) {
                        Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()).padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedTextField(
                                name, { name = it; nameFixed = true; placeId = null },
                                Modifier.fillMaxWidth(), singleLine = true,
                                label = { Text(stringResource(R.string.place_name)) },
                                placeholder = { Text(stringResource(R.string.place_pinned)) },
                                leadingIcon = { Icon(Icons.Outlined.Place, null) },
                            )
                            val radiusText = stringResource(R.string.place_radius, radius.roundToInt())
                            Text(radiusText, style = MaterialTheme.typography.labelLarge, color = colors.onSurfaceVariant)
                            Slider(
                                radius, { radius = (it / 50f).roundToInt() * 50f; measure() },
                                Modifier.semantics { stateDescription = radiusText },
                                valueRange = PlaceReminder.MIN_RADIUS.toFloat()..PlaceReminder.MAX_RADIUS.toFloat(),
                            )
                            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                                PlaceTrigger.entries.forEachIndexed { i, t ->
                                    SegmentedButton(
                                        selected = trigger == t,
                                        onClick = { haptic(HapticFeedbackType.SegmentTick); trigger = t },
                                        shape = SegmentedButtonDefaults.itemShape(i, PlaceTrigger.entries.size),
                                        icon = { if (roomy) SegmentedButtonDefaults.Icon(trigger == t) },
                                    ) { Text(stringResource(if (t == PlaceTrigger.Arrive) R.string.place_arrive else R.string.place_leave), maxLines = 1, autoSize = shrinkToFit()) }
                                }
                            }
                            Row(Modifier.heightIn(min = 48.dp).toggleable(everyVisit, role = Role.Switch) { everyVisit = it }, verticalAlignment = Alignment.CenterVertically) {
                                HelpTitle(stringResource(R.string.place_every_visit), stringResource(R.string.place_every_visit_sub), Modifier.weight(1f))
                                Switch(everyVisit, null)
                            }
                            if (placeId == null) {
                                // The whole row is the switch, read with its title.
                                Row(Modifier.heightIn(min = 48.dp).toggleable(savePlace, role = Role.Switch) { savePlace = it }, verticalAlignment = Alignment.CenterVertically) {
                                    Text(stringResource(R.string.place_save), Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
                                    Switch(savePlace, null)
                                }
                                if (savePlace) {
                                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        PlaceKind.entries.forEach { k ->
                                            FilterChip(
                                                selected = saveKind == k,
                                                onClick = {
                                                    saveKind = k
                                                    // Home and Work name themselves, unless already named.
                                                    if (k != PlaceKind.Other && (!nameFixed || name.isBlank())) { name = resources.getString(k.label()); nameFixed = true }
                                                },
                                                label = { Text(stringResource(k.label())) },
                                                leadingIcon = { Icon(k.icon(), null, Modifier.size(18.dp)) },
                                            )
                                        }
                                    }
                                }
                            }
                        }
                            HorizontalDivider(Modifier.padding(horizontal = 20.dp), color = colors.outlineVariant.copy(alpha = 0.5f))
                            Row(Modifier.padding(start = 20.dp, end = 20.dp, top = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                                if (initial != null) TextButton(onClick = { haptic(HapticFeedbackType.Reject); onSet(null) }) { Text(stringResource(R.string.place_remove), color = colors.error, maxLines = 1, autoSize = shrinkToFit()) }
                                Spacer(Modifier.weight(1f))
                                TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel), maxLines = 1, autoSize = shrinkToFit()) }
                                Spacer(Modifier.width(8.dp))
                                Button(onClick = ::confirm, enabled = center != null) { Text(stringResource(R.string.set_reminder), maxLines = 1, autoSize = shrinkToFit()) }
                            }
                        }
                    }
                }
            }
        }
    }

internal fun PlaceKind.icon() = when (this) {
    PlaceKind.Home -> Icons.Rounded.Home
    PlaceKind.Work -> Icons.Rounded.Work
    PlaceKind.Other -> Icons.Outlined.Place
}

private val ReminderSaver = Saver<PlaceReminder?, String>(
    save = { r -> r?.let { AppJson.encodeToString(PlaceReminder.serializer(), it) } },
    restore = { AppJson.decodeFromString(PlaceReminder.serializer(), it) },
)

internal fun PlaceKind.label() = when (this) {
    PlaceKind.Home -> R.string.place_home
    PlaceKind.Work -> R.string.place_work
    PlaceKind.Other -> R.string.place_other
}

/** A MapLibre map, following the screen's lifecycle. */
@Composable
private fun MapLibreView(style: String, onReady: (MapLibreMap) -> Unit) {
    val context = LocalContext.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val view = remember {
        MapLibre.getInstance(context)
        MapRequests.use()
        MapView(context).apply { onCreate(null) }
    }
    var ready by remember { mutableStateOf<MapLibreMap?>(null) }
    DisposableEffect(lifecycle) {
        val observer = LifecycleEventObserver { _, e ->
            when (e) {
                Lifecycle.Event.ON_START -> view.onStart()
                Lifecycle.Event.ON_RESUME -> view.onResume()
                Lifecycle.Event.ON_PAUSE -> view.onPause()
                Lifecycle.Event.ON_STOP -> view.onStop()
                else -> Unit
            }
        }
        lifecycle.addObserver(observer)
        // Opened over a running screen: catch up with it.
        if (lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) view.onStart()
        if (lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) view.onResume()
        onDispose {
            lifecycle.removeObserver(observer)
            view.onPause(); view.onStop(); view.onDestroy()
        }
    }
    LaunchedEffect(Unit) {
        view.getMapAsync { m -> m.setStyle(Style.Builder().fromJson(style)) { ready = m; onReady(m) } }
    }
    // A theme change (light/dark, colors) redraws the map in the new colors.
    LaunchedEffect(style) { ready?.setStyle(Style.Builder().fromJson(style)) }
    AndroidView({ view }, Modifier.fillMaxSize())
}

/** In place of the map, on phones that can't show it: search or "I'm here" still set the place. */
@Composable
private fun NoMap(placed: Boolean) {
    val colors = MaterialTheme.colorScheme
    Box(Modifier.fillMaxSize().background(colors.surfaceContainerHigh), contentAlignment = Alignment.Center) {
        Column(Modifier.padding(horizontal = 32.dp).padding(top = 96.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(if (placed) Icons.Rounded.LocationOn else Icons.Outlined.Place, null, Modifier.size(40.dp), tint = colors.primary)
            Spacer(Modifier.height(12.dp))
            Text(
                stringResource(R.string.place_no_map), style = MaterialTheme.typography.bodyMedium,
                color = colors.onSurfaceVariant, textAlign = TextAlign.Center,
            )
        }
    }
}
