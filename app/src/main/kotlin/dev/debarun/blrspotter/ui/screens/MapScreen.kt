package dev.debarun.blrspotter.ui.screens

import androidx.compose.runtime.saveable.rememberSaveable
import dev.debarun.blrspotter.ui.components.TrailOverlay
import android.Manifest
import android.content.pm.PackageManager
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.debarun.blrspotter.SpotterViewModel
import dev.debarun.blrspotter.core.Blr
import dev.debarun.blrspotter.core.Geo
import dev.debarun.blrspotter.core.LatLon
import dev.debarun.blrspotter.core.MovementKind
import dev.debarun.blrspotter.core.ScoredSpot
import dev.debarun.blrspotter.data.MapStyle
import dev.debarun.blrspotter.ui.Fmt
import dev.debarun.blrspotter.ui.components.MapControls
import dev.debarun.blrspotter.ui.components.MapIcons
import dev.debarun.blrspotter.ui.components.ScoreBadge
import dev.debarun.blrspotter.ui.components.SpotterCard
import dev.debarun.blrspotter.ui.components.TrafficPolling
import dev.debarun.blrspotter.ui.theme.Golden
import dev.debarun.blrspotter.ui.theme.isDark
import dev.debarun.blrspotter.ui.theme.scoreColor
import org.osmdroid.config.Configuration
import org.osmdroid.events.ZoomEvent
import org.osmdroid.events.ScrollEvent
import org.osmdroid.events.MapListener
import org.osmdroid.events.DelayedMapListener
import dev.debarun.blrspotter.ui.components.WorldStatus
import dev.debarun.blrspotter.ui.components.AircraftCard
import dev.debarun.blrspotter.ui.components.AircraftSearchBar
import dev.debarun.blrspotter.ui.components.AircraftOverlay
import dev.debarun.blrspotter.core.GeoBox
import dev.debarun.blrspotter.core.Lookup
import kotlinx.coroutines.delay
import androidx.lifecycle.repeatOnLifecycle
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.material3.CircularProgressIndicator
import org.osmdroid.tileprovider.tilesource.ITileSource
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.tileprovider.tilesource.XYTileSource
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.CustomZoomButtonsController
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.CopyrightOverlay
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.Polyline
import org.osmdroid.views.overlay.mylocation.GpsMyLocationProvider
import org.osmdroid.views.overlay.mylocation.MyLocationNewOverlay

/**
 * Dark map: the standard OpenStreetMap tiles with their colours inverted and turned back 180 degrees in hue,
 * so water stays blue. This needs no third-party tile service or API key.
 */
private val DARK_TILES: ColorMatrixColorFilter by lazy {
    val invert = ColorMatrix(floatArrayOf(
        -1f, 0f, 0f, 0f, 255f,
        0f, -1f, 0f, 0f, 255f,
        0f, 0f, -1f, 0f, 255f,
        0f, 0f, 0f, 1f, 0f,
    ))
    val hue = ColorMatrix(floatArrayOf(
        -0.574f, 1.430f, 0.144f, 0f, 0f,
        0.426f, 0.430f, 0.144f, 0f, 0f,
        0.426f, 1.430f, -0.856f, 0f, 0f,
        0f, 0f, 0f, 1f, 0f,
    ))
    val soften = ColorMatrix().apply { setSaturation(0.7f) }
    val dim = ColorMatrix(floatArrayOf(
        0.85f, 0f, 0f, 0f, 0f,
        0f, 0.85f, 0f, 0f, 0f,
        0f, 0f, 0.85f, 0f, 0f,
        0f, 0f, 0f, 1f, 0f,
    ))
    invert.postConcat(hue); invert.postConcat(soften); invert.postConcat(dim)
    ColorMatrixColorFilter(invert)
}

/** What the map view was last built with, so a refresh of the aircraft does not rebuild the whole map. */
private class MapBuilt { var key: List<Any?>? = null; var dark: Boolean? = null }

private fun gp(p: LatLon) = GeoPoint(p.lat, p.lon)

/** Tells the view model which part of the world is on screen so it can load the aircraft there. */
private fun reportViewport(m: MapView, vm: SpotterViewModel) {
    if (m.width == 0 || m.height == 0) return
    val bb = m.boundingBox
    val c = m.mapCenter
    val half = GeoPoint(bb.latNorth, bb.lonEast).distanceToAsDouble(GeoPoint(bb.latSouth, bb.lonWest)) / 2.0
    vm.setViewport(LatLon(c.latitude, c.longitude), Lookup.viewRadiusNm(half), GeoBox(bb.latSouth, bb.lonWest, bb.latNorth, bb.lonEast))
}

@Composable
fun MapScreen(vm: SpotterViewModel, pad: PaddingValues) {
    val s by vm.settings.collectAsStateWithLifecycle()
    val plan by vm.planResult.collectAsStateWithLifecycle()
    val world by vm.world.collectAsStateWithLifecycle()
    val selectedHex by vm.selectedHex.collectAsStateWithLifecycle()
    val following by vm.following.collectAsStateWithLifecycle()
    val details by vm.details.collectAsStateWithLifecycle()
    val saved by vm.saved.collectAsStateWithLifecycle()
    val focus by vm.focus.collectAsStateWithLifecycle()
    val flowNow by vm.flowNow.collectAsStateWithLifecycle()
    val ctx = LocalContext.current
    val owner = LocalLifecycleOwner.current
    val dark = isDark(s.theme)
    val darkMap = when (s.mapStyle) { MapStyle.DARK -> true; MapStyle.LIGHT -> false; MapStyle.AUTO -> dark }
    val built = remember { MapBuilt() }
    val cs = MaterialTheme.colorScheme
    if (s.showTraffic) TrafficPolling(vm, s)

    var selected by remember { mutableStateOf<ScoredSpot?>(null) }
    var located by remember { mutableStateOf(false) }
    val locatedNow = located

    val map = remember {
        MapView(ctx).apply {
            setMultiTouchControls(true)
            zoomController.setVisibility(CustomZoomButtonsController.Visibility.NEVER)
            minZoomLevel = 3.0
            maxZoomLevel = 19.0
            isTilesScaledToDpi = true
            controller.setZoom(12.6)
            controller.setCenter(GeoPoint(Blr.arp.lat, Blr.arp.lon))
            addMapListener(
                DelayedMapListener(
                    object : MapListener {
                        override fun onScroll(event: ScrollEvent?): Boolean { reportViewport(this@apply, vm); return false }
                        override fun onZoom(event: ZoomEvent?): Boolean { reportViewport(this@apply, vm); return false }
                    },
                    500,
                ),
            )
        }
    }
    val aircraftOverlay = remember(map) { AircraftOverlay(map) }
    val trailOverlay = remember(map) { TrailOverlay(map) }
    val trail by vm.trail.collectAsStateWithLifecycle()
    var cardOpen by rememberSaveable { mutableStateOf(true) }
    SideEffect { aircraftOverlay.onTap = { ac -> vm.select(ac?.hex); if (ac != null) selected = null } }
    val myLoc = remember { MyLocationNewOverlay(GpsMyLocationProvider(ctx).apply { setLocationUpdateMinTime(3_000L); setLocationUpdateMinDistance(5f) }, map) }

    DisposableEffect(owner) {
        val obs = LifecycleEventObserver { _, e ->
            when (e) {
                Lifecycle.Event.ON_RESUME -> { map.onResume(); if (located) myLoc.enableMyLocation() }
                Lifecycle.Event.ON_PAUSE -> { map.onPause(); myLoc.disableMyLocation() }
                else -> {}
            }
        }
        owner.lifecycle.addObserver(obs)
        onDispose { owner.lifecycle.removeObserver(obs); myLoc.disableMyLocation(); map.onDetach() }
    }

    val askLocation = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { r ->
        if (r.values.any { it }) { located = true; myLoc.enableMyLocation(); myLoc.runOnFirstFix { map.post { myLoc.myLocation?.let { map.controller.animateTo(it) } } } }
    }
    fun locate() {
        val ok = ContextCompat.checkSelfPermission(ctx, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
            ContextCompat.checkSelfPermission(ctx, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        if (ok) {
            located = true; myLoc.enableMyLocation()
            myLoc.myLocation?.let { map.controller.animateTo(it) }
        } else askLocation.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))
    }

    // jump to a spot chosen elsewhere
    LaunchedEffect(focus, plan) {
        val f = focus ?: return@LaunchedEffect
        map.controller.setZoom(15.5)
        map.controller.animateTo(gp(f))
        selected = plan?.spots?.firstOrNull { it.pos == f }
        vm.focus.value = null
    }

    // live aircraft: refresh while the map is on screen, and glide them between updates
    val pollSec by rememberUpdatedState(maxOf(6, s.pollSec))
    val autoOn by rememberUpdatedState(s.autoRefresh && s.showTraffic)
    LaunchedEffect(owner) {
        owner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            delay(400)
            reportViewport(map, vm)
            if (autoOn) vm.refreshWorld()
            while (true) {
                delay(pollSec * 1000L)
                if (autoOn) vm.refreshWorld()
            }
        }
    }
    LaunchedEffect(owner) {
        owner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (true) { delay(1000); map.invalidate() }
        }
    }
    val selectedAc = remember(world.aircraft, selectedHex) { world.aircraft.firstOrNull { it.hex == selectedHex } }
    LaunchedEffect(world.at, following, selectedHex) {
        val pos = selectedAc?.pos
        if (following && pos != null) map.controller.animateTo(gp(pos))
    }

    val p = plan
    val spots = p?.spots.orEmpty()
    val colSecondary = cs.secondary.toArgb()
    val colTertiary = cs.tertiary.toArgb()
    val colPrimary = Golden.toArgb()
    val colSurface = cs.surfaceContainerHigh.toArgb()
    val colOnSurface = cs.onSurface.toArgb()
    val colBg = cs.background.toArgb()

    Box(Modifier.fillMaxSize()) {
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { map },
            update = { m ->
                // tiles: set once; only the colour filter follows the theme
                if (m.tileProvider.tileSource !== TileSourceFactory.MAPNIK) m.setTileSource(TileSourceFactory.MAPNIK)
                if (built.dark != darkMap) {
                    built.dark = darkMap
                    m.overlayManager.tilesOverlay.setColorFilter(if (darkMap) DARK_TILES else null)
                }
                val key = listOf(
                    flowNow.flow, s.showCorridors, s.showSunRay, p?.sun?.azimuth, saved, spots, selected, locatedNow, s.showTraffic,
                    colSecondary, colTertiary, colPrimary, colSurface, colOnSurface,
                )
                if (built.key != key) {
                built.key = key
                m.overlays.clear()
                m.overlays.add(CopyrightOverlay(ctx))
                val ctxR = ctx

                fun line(points: List<LatLon>, color: Int, width: Float, dashed: Boolean = false) = Polyline(m).apply {
                    setPoints(points.map(::gp))
                    outlinePaint.color = color
                    outlinePaint.strokeWidth = width
                    outlinePaint.strokeCap = android.graphics.Paint.Cap.ROUND
                    if (dashed) outlinePaint.pathEffect = android.graphics.DashPathEffect(floatArrayOf(28f, 20f), 0f)
                    setOnClickListener { _, _, _ -> false }
                }

                val flow = flowNow.flow
                if (s.showCorridors) {
                    for (r in Blr.runways) {
                        val land = r.nearEnd(flow).threshold
                        val far = r.farEnd(flow).threshold
                        val hdg = r.headingOf(flow)
                        m.overlays.add(line(listOf(Geo.destination(land, hdg + 180, 9000.0), land), colSecondary, 5f, dashed = true))
                        m.overlays.add(line(listOf(far, Geo.destination(far, hdg, 9000.0)), colTertiary, 5f, dashed = true))
                    }
                }
                for (r in Blr.runways) {
                    m.overlays.add(line(listOf(r.low.threshold, r.high.threshold), colOnSurface, 9f))
                    for (e in listOf(r.low, r.high)) {
                        m.overlays.add(Marker(m).apply {
                            position = gp(e.threshold)
                            icon = MapIcons.label(ctxR, e.ident, colSurface, colOnSurface)
                            setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
                            setInfoWindow(null)
                            setOnMarkerClickListener { _, _ -> true }
                        })
                    }
                }
                if (s.showSunRay && p != null) {
                    m.overlays.add(line(listOf(Blr.arp, Geo.destination(Blr.arp, p.sun.azimuth, 4500.0)), colPrimary, 6f))
                    m.overlays.add(Marker(m).apply {
                        position = gp(Geo.destination(Blr.arp, p.sun.azimuth, 4500.0))
                        icon = MapIcons.badge(ctxR, "☀", colPrimary, 0xFF3B2500.toInt(), 26f)
                        setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
                        setInfoWindow(null)
                        setOnMarkerClickListener { _, _ -> true }
                    })
                }
                saved.forEach { sv ->
                    m.overlays.add(Marker(m).apply {
                        position = GeoPoint(sv.lat, sv.lon)
                        icon = MapIcons.badge(ctxR, "★", colSecondary, 0xFF00344F.toInt(), 24f)
                        setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
                        title = sv.name
                        setInfoWindow(null)
                        setOnMarkerClickListener { _, _ -> true }
                    })
                }
                m.overlays.add(trailOverlay)
                if (s.showTraffic) m.overlays.add(aircraftOverlay)
                spots.forEachIndexed { i, sp ->
                    m.overlays.add(Marker(m).apply {
                        position = gp(sp.pos)
                        icon = MapIcons.badge(ctxR, "${i + 1}", if (sp == selected) colPrimary else colSurface, colOnSurface, 32f)
                        setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
                        setInfoWindow(null)
                        setOnMarkerClickListener { _, _ -> selected = sp; vm.select(null); true }
                    })
                }
                if (locatedNow) m.overlays.add(myLoc)
                }
                val dep = details?.takeIf { it.hex == selectedHex }?.route?.origin
                trailOverlay.points = if (trail.on && trail.hex == selectedHex && trail.points.isNotEmpty()) {
                    // only this flight, and end the ribbon on the aircraft's latest position so it reaches the plane
                    val now = world.aircraft.firstOrNull { it.hex == selectedHex }
                    dev.debarun.blrspotter.core.Trail.currentFlight(trail.points, dep?.pos) +
                        listOfNotNull(now?.pos?.let { dev.debarun.blrspotter.core.TrailPoint(it, now.altFt?.toDouble(), now.onGround) })
                } else emptyList()
                trailOverlay.origin = dep?.pos
                trailOverlay.originCode = dep?.code
                aircraftOverlay.aircraft = world.aircraft
                aircraftOverlay.fetchedAtMs = world.at?.toEpochMilli() ?: 0L
                aircraftOverlay.selectedHex = selectedHex
                m.invalidate()
            },
        )

        Column(
            Modifier.statusBarsPadding().padding(top = 8.dp, start = 12.dp, end = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            AircraftSearchBar(vm) { ac ->
                vm.pickAircraft(ac)
                ac.pos?.let { map.controller.setZoom(maxOf(map.zoomLevelDouble, 8.5)); map.controller.animateTo(gp(it)) }
            }
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(s.showCorridors, { vm.update { it.copy(showCorridors = !it.showCorridors) } }, { Text("Flight paths") })
                FilterChip(s.showSunRay, { vm.update { it.copy(showSunRay = !it.showSunRay) } }, { Text("Sun ray") })
                FilterChip(s.showTraffic, { vm.update { it.copy(showTraffic = !it.showTraffic) } }, { Text("Live aircraft") })
            }
            if (s.showTraffic) WorldStatus(world)
        }

        Column(
            Modifier.align(Alignment.BottomEnd).padding(end = 12.dp, bottom = pad.calculateBottomPadding() + (if (selectedAc != null) (if (cardOpen) (if (trail.on && trail.points.isNotEmpty()) 350.dp else 300.dp) else (if (trail.on && trail.points.isNotEmpty()) 200.dp else 170.dp)) else if (selected != null) 190.dp else 12.dp)),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            MapControls(
                busy = world.busy,
                onScan = { vm.refreshWorld(force = true) },
                onLocate = { locate() },
                onAirport = { map.controller.animateTo(GeoPoint(Blr.arp.lat, Blr.arp.lon)); map.controller.setZoom(12.6) },
            )
        }

        selectedAc?.let { ac ->
            AircraftCard(
                ac, details?.takeIf { it.hex == ac.hex }, following, trail, onTrail = { vm.toggleTrail() }, expanded = cardOpen, onExpandedChange = { cardOpen = it },
                onFollow = { vm.toggleFollow() }, onClose = { vm.select(null) },
                modifier = Modifier.align(Alignment.BottomCenter).padding(start = 12.dp, end = 12.dp, bottom = pad.calculateBottomPadding() + 12.dp),
            )
        }

        selected?.takeIf { selectedAc == null }?.let { sp ->
            val idx = spots.indexOf(sp) + 1
            SpotterCard(
                Modifier.align(Alignment.BottomCenter).padding(start = 12.dp, end = 12.dp, bottom = pad.calculateBottomPadding() + 12.dp),
                container = cs.surfaceContainerHigh, opacity = 0.95f,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    ScoreBadge(sp.score)
                    Column(Modifier.weight(1f)) {
                        Text("$idx. ${sp.brief?.title ?: sp.roadName ?: "Unnamed road"}", style = MaterialTheme.typography.titleMedium)
                        Text(
                            sp.brief?.where ?: "RWY ${sp.runwayIdent} · face ${Fmt.bearing(sp.lookBearing)} · ${Fmt.dist(sp.subjectDistM, s)} to the action",
                            style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant,
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(onClick = { openNavigation(ctx, sp) }) { Text("Navigate") }
                    FilledTonalButton(onClick = { vm.saveSpot(sp.roadName ?: "Photo spot", sp.pos) }) { Text("Save") }
                    TextButton(onClick = { selected = null }) { Text("Close") }
                }
            }
        }
    }
}
