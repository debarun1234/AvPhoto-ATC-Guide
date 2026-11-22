package dev.debarun.blrspotter.ui.screens

import android.Manifest
import android.content.pm.PackageManager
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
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
import dev.debarun.blrspotter.ui.components.MapIcons
import dev.debarun.blrspotter.ui.components.ScoreBadge
import dev.debarun.blrspotter.ui.components.SpotterCard
import dev.debarun.blrspotter.ui.components.TrafficPolling
import dev.debarun.blrspotter.ui.theme.Golden
import dev.debarun.blrspotter.ui.theme.isDark
import dev.debarun.blrspotter.ui.theme.scoreColor
import org.osmdroid.config.Configuration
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

private fun carto(kind: String) = XYTileSource(
    "Carto-$kind", 0, 20, 256, ".png",
    arrayOf("a", "b", "c", "d").map { "https://$it.basemaps.cartocdn.com/${kind}_all/" }.toTypedArray(),
    "© OpenStreetMap contributors © CARTO",
)

private fun tileSource(style: MapStyle, dark: Boolean): ITileSource {
    val eff = if (style == MapStyle.AUTO) (if (dark) MapStyle.DARK else MapStyle.STANDARD) else style
    return when (eff) {
        MapStyle.LIGHT -> carto("light")
        MapStyle.DARK -> carto("dark")
        else -> TileSourceFactory.MAPNIK
    }
}

private fun gp(p: LatLon) = GeoPoint(p.lat, p.lon)

@Composable
fun MapScreen(vm: SpotterViewModel, pad: PaddingValues) {
    val s by vm.settings.collectAsStateWithLifecycle()
    val plan by vm.planResult.collectAsStateWithLifecycle()
    val traffic by vm.traffic.collectAsStateWithLifecycle()
    val saved by vm.saved.collectAsStateWithLifecycle()
    val focus by vm.focus.collectAsStateWithLifecycle()
    val flowNow by vm.flowNow.collectAsStateWithLifecycle()
    val ctx = LocalContext.current
    val owner = LocalLifecycleOwner.current
    val dark = isDark(s.theme)
    val cs = MaterialTheme.colorScheme
    if (s.showTraffic) TrafficPolling(vm, s)

    var selected by remember { mutableStateOf<ScoredSpot?>(null) }
    var located by remember { mutableStateOf(false) }
    val locatedNow = located

    val map = remember {
        MapView(ctx).apply {
            setMultiTouchControls(true)
            zoomController.setVisibility(CustomZoomButtonsController.Visibility.NEVER)
            minZoomLevel = 8.0
            maxZoomLevel = 19.0
            isTilesScaledToDpi = true
            controller.setZoom(12.6)
            controller.setCenter(GeoPoint(Blr.arp.lat, Blr.arp.lon))
        }
    }
    val myLoc = remember { MyLocationNewOverlay(GpsMyLocationProvider(ctx), map) }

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

    val p = plan
    val spots = p?.spots.orEmpty()
    val snapTraffic = traffic.value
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
                m.setTileSource(tileSource(s.mapStyle, dark))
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
                if (s.showTraffic && snapTraffic != null) {
                    val moving = snapTraffic.moves.associateBy { it.ac.hex }
                    snapTraffic.aircraft.forEach { ac ->
                        val pos = ac.pos ?: return@forEach
                        if (ac.onGround) return@forEach
                        val mv = moving[ac.hex]
                        val color = when (mv?.kind) {
                            MovementKind.ARRIVAL -> colSecondary
                            MovementKind.DEPARTURE -> colTertiary
                            null -> 0xFF9AA5B8.toInt()
                        }
                        m.overlays.add(Marker(m).apply {
                            position = gp(pos)
                            icon = MapIcons.aircraft(ctxR, color, (ac.track ?: 0.0).toFloat(), if (mv != null) 28f else 20f)
                            setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
                            setInfoWindow(null)
                            setOnMarkerClickListener { _, _ -> true }
                        })
                    }
                }
                spots.forEachIndexed { i, sp ->
                    m.overlays.add(Marker(m).apply {
                        position = gp(sp.pos)
                        icon = MapIcons.badge(ctxR, "${i + 1}", if (sp == selected) colPrimary else colSurface, colOnSurface, 32f)
                        setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
                        setInfoWindow(null)
                        setOnMarkerClickListener { _, _ -> selected = sp; true }
                    })
                }
                if (locatedNow) m.overlays.add(myLoc)
                m.invalidate()
            },
        )

        // layer toggles
        Row(
            Modifier.statusBarsPadding().padding(top = 8.dp, start = 12.dp, end = 12.dp).horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            FilterChip(s.showCorridors, { vm.update { it.copy(showCorridors = !it.showCorridors) } }, { Text("Flight paths") })
            FilterChip(s.showSunRay, { vm.update { it.copy(showSunRay = !it.showSunRay) } }, { Text("Sun ray") })
            FilterChip(s.showTraffic, { vm.update { it.copy(showTraffic = !it.showTraffic) } }, { Text("Live aircraft") })
        }

        Column(
            Modifier.align(Alignment.BottomEnd).padding(end = 12.dp, bottom = pad.calculateBottomPadding() + (if (selected != null) 190.dp else 12.dp)),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            SmallFloatingActionButton(onClick = { locate() }) { Text("◎") }
            SmallFloatingActionButton(onClick = { map.controller.animateTo(GeoPoint(Blr.arp.lat, Blr.arp.lon)); map.controller.setZoom(12.6) }) { Text("✈") }
        }

        selected?.let { sp ->
            val idx = spots.indexOf(sp) + 1
            SpotterCard(
                Modifier.align(Alignment.BottomCenter).padding(start = 12.dp, end = 12.dp, bottom = pad.calculateBottomPadding() + 12.dp),
                container = cs.surfaceContainerHigh,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    ScoreBadge(sp.score)
                    Column(Modifier.weight(1f)) {
                        Text("$idx. ${sp.roadName ?: "Unnamed road"}", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "RWY ${sp.runwayIdent} · face ${Fmt.bearing(sp.lookBearing)} · ${Fmt.dist(sp.subjectDistM, s)} to the action",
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
