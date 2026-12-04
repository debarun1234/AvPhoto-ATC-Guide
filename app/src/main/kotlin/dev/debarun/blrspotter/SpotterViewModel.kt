package dev.debarun.blrspotter

import dev.debarun.blrspotter.core.Carry
import dev.debarun.blrspotter.core.TrailPoint
import dev.debarun.blrspotter.core.Trail
import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import dev.debarun.blrspotter.core.Adsb
import dev.debarun.blrspotter.data.WorldFeed
import dev.debarun.blrspotter.core.GeoBox
import dev.debarun.blrspotter.core.SpotBrief
import dev.debarun.blrspotter.core.Lookup
import dev.debarun.blrspotter.core.QueryKind
import dev.debarun.blrspotter.core.RouteInfo
import dev.debarun.blrspotter.core.AircraftInfo
import dev.debarun.blrspotter.core.AircraftDb
import dev.debarun.blrspotter.core.Aircraft
import dev.debarun.blrspotter.core.RouteGuess
import dev.debarun.blrspotter.core.Airports
import dev.debarun.blrspotter.core.AirportRef
import dev.debarun.blrspotter.core.Blr
import dev.debarun.blrspotter.core.Candidate
import dev.debarun.blrspotter.core.Confidence
import dev.debarun.blrspotter.core.Flow
import dev.debarun.blrspotter.core.FlowDecision
import dev.debarun.blrspotter.core.FlowEstimate
import dev.debarun.blrspotter.core.FlowPredictor
import dev.debarun.blrspotter.core.FlowSource
import dev.debarun.blrspotter.core.HourlyWx
import dev.debarun.blrspotter.core.Lens
import dev.debarun.blrspotter.core.LatLon
import dev.debarun.blrspotter.core.Metar
import dev.debarun.blrspotter.core.Taf
import dev.debarun.blrspotter.core.Movement
import dev.debarun.blrspotter.core.Osm
import dev.debarun.blrspotter.core.OsmSnapshot
import dev.debarun.blrspotter.core.ScoredSpot
import dev.debarun.blrspotter.core.Shot
import dev.debarun.blrspotter.core.ShotRequest
import dev.debarun.blrspotter.core.Geo
import dev.debarun.blrspotter.core.Walls
import dev.debarun.blrspotter.core.Side
import dev.debarun.blrspotter.core.SpotEngine
import dev.debarun.blrspotter.core.Sun
import dev.debarun.blrspotter.core.Traffic
import dev.debarun.blrspotter.core.Weather
import dev.debarun.blrspotter.data.DistUnit
import dev.debarun.blrspotter.data.FlowMode
import dev.debarun.blrspotter.data.Net
import dev.debarun.blrspotter.data.OsmStore
import dev.debarun.blrspotter.data.SavedSpot
import dev.debarun.blrspotter.data.SavedStore
import dev.debarun.blrspotter.data.Settings
import dev.debarun.blrspotter.data.SettingsRepo
import dev.debarun.blrspotter.data.SlotMode
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZonedDateTime
import java.util.UUID
import kotlin.math.abs
import kotlin.math.roundToInt

data class Fetched<T>(
    val value: T? = null,
    val at: Instant? = null,
    val error: String? = null,
    val busy: Boolean = false,
)

data class TrafficSnapshot(
    val aircraft: List<Aircraft>,
    val moves: List<Movement>,
    val flow: FlowEstimate?,
)

/** Live aircraft in the map view, from the community ADS-B feeds. */
data class WorldState(
    val aircraft: List<Aircraft> = emptyList(),
    val at: Instant? = null,
    val busy: Boolean = false,
    val error: String? = null,
    val source: String? = null,
    val radiusNm: Int = 0,
    /** True for a zoomed-out view served by the regional feed (no type or registration until an aircraft is tapped). */
    val wide: Boolean = false,
    /** Shown in the status line when the view could only be partly served. */
    val note: String? = null,
)

/** Why a route is or is not shown for an aircraft. */
enum class RouteStatus { FOUND, NONE, CONTRADICTS, UNAVAILABLE }

/** What is known about the tapped aircraft beyond its position. */
data class AircraftDetails(
    val hex: String,
    val route: RouteInfo? = null,
    val routeStatus: RouteStatus = RouteStatus.NONE,
    val info: AircraftInfo? = null,
    val loading: Boolean = true,
    /** Airports worked out from the aircraft's own movement, only when there is no scheduled route to show. */
    val guess: RouteInfo? = null,
)

/** The flight path of the selected aircraft, loaded only when asked for. */
data class TrailState(
    val hex: String? = null,
    val on: Boolean = false,
    val busy: Boolean = false,
    val points: List<TrailPoint> = emptyList(),
    val error: String? = null,
)

data class SearchState(
    val query: String = "",
    val busy: Boolean = false,
    val results: List<Aircraft> = emptyList(),
    val message: String? = null,
)

data class RoadsState(
    val have: Int = 0,
    val total: Int = 0,
    val busy: Boolean = false,
    val done: Int = 0,
    val todo: Int = 0,
    val failed: Int = 0,
    val updatedMs: Long? = null,
    val message: String? = null,
)

data class PlanInput(
    val date: LocalDate,
    val slot: SlotMode = SlotMode.NEXT,
    val customMinutes: Int = 17 * 60 + 30,
)

data class PlanResult(
    val date: LocalDate,
    val day: Sun.Day,
    val window: Sun.Window?,
    val timeUsed: Instant,
    val sun: Sun.Position,
    val lightLabel: String,
    val flow: FlowDecision,
    val flowFromForecast: Boolean,
    val spots: List<ScoredSpot>,
    val usingRoads: Boolean,
    val candidateCount: Int,
    val cloudPct: Double?,
    val skyText: String?,
    val savedScores: Map<String, ScoredSpot?>,
    val request: ShotRequest,
    val notes: List<String>,
)

/** What the planner is doing right now, for the progress card on the Plan screen. */
data class PlanProgress(val label: String, val fraction: Float, val done: List<String>)

private data class PlanKey(
    val flowMode: FlowMode, val shot: Shot, val light: dev.debarun.blrspotter.core.LightPref,
    val cls: dev.debarun.blrspotter.core.AircraftClass, val north: Boolean, val south: Boolean,
    val lensMm: Float, val goldenTop: Int, val radiusKm: Int, val keepOutM: Int, val zoneM: Int, val calmKt: Int,
    val wallFt: Int, val imperial: Boolean,
)

@OptIn(ExperimentalCoroutinesApi::class)
class SpotterViewModel(app: Application) : AndroidViewModel(app) {
    private val repo = SettingsRepo(app)
    private val savedStore = SavedStore(app)
    private val osm = OsmStore(File(app.filesDir, "osm"), app.assets)

    val settings: StateFlow<Settings> = repo.flow.stateIn(viewModelScope, SharingStarted.Eagerly, Settings())
    val saved: StateFlow<List<SavedSpot>> = savedStore.flow.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    private val _now = MutableStateFlow(Instant.now())
    val now: StateFlow<Instant> = _now.asStateFlow()

    private val _metar = MutableStateFlow(Fetched<Metar>())
    val metar: StateFlow<Fetched<Metar>> = _metar.asStateFlow()
    private val _taf = MutableStateFlow(Fetched<Taf>())
    val taf: StateFlow<Fetched<Taf>> = _taf.asStateFlow()
    private val _forecast = MutableStateFlow(Fetched<List<HourlyWx>>())
    val forecast: StateFlow<Fetched<List<HourlyWx>>> = _forecast.asStateFlow()
    private val _traffic = MutableStateFlow(Fetched<TrafficSnapshot>())
    val traffic: StateFlow<Fetched<TrafficSnapshot>> = _traffic.asStateFlow()
    private val _roads = MutableStateFlow(RoadsState())
    val roads: StateFlow<RoadsState> = _roads.asStateFlow()
    private val snapshot = MutableStateFlow<OsmSnapshot?>(null)

    private val _plan = MutableStateFlow(PlanInput(LocalDate.now(Blr.zone)))
    val planInput: StateFlow<PlanInput> = _plan.asStateFlow()

    /** Position the map should centre on when it opens (set by "Show on map"). */
    val focus = MutableStateFlow<LatLon?>(null)

    val ready: Boolean get() = settings.value.loaded

    val flowNow: StateFlow<FlowDecision> = combine(settings, traffic, metar) { s, t, m ->
        val manual = when (s.flowMode) { FlowMode.EAST -> Flow.EAST; FlowMode.WEST -> Flow.WEST; FlowMode.AUTO -> null }
        val mv = m.value
        val call = mv?.let { FlowPredictor.fromWind(it.windDir?.toDouble(), it.windKt.toDouble(), s.calmKt.toDouble()) }
        val text = mv?.let { "Wind ${it.windDir?.let { d -> "%03d".format(d) } ?: "variable"}° ${it.windKt} kt" }
        FlowPredictor.now(manual, t.value?.flow, call, text)
    }.stateIn(viewModelScope, SharingStarted.Eagerly, FlowDecision(Flow.EAST, Confidence.LOW, FlowSource.DEFAULT, "Loading"))

    private var candidateKey: List<Any?>? = null
    private var candidateCache: List<Candidate> = emptyList()
    private val gridCache: List<Candidate> by lazy { SpotEngine.gridCandidates() }

    val planResult: StateFlow<PlanResult?>

    private val _progress = MutableStateFlow<PlanProgress?>(null)
    val progress: StateFlow<PlanProgress?> = _progress

    init {
        val key = settings.map {
            PlanKey(it.flowMode, it.shot, it.light, it.aircraftClass, it.sideNorth, it.sideSouth, it.lensMm,
                it.goldenTop, it.radiusKm, it.keepOutM, it.zoneM, it.calmKt, it.wallFt, it.distUnit == DistUnit.IMPERIAL)
        }.distinctUntilChanged()
        val minute = _now.map { it.epochSecond / 60 }.distinctUntilChanged()
        val a = combine(key, _plan, flowNow, forecast, snapshot) { k, p, f, fc, sn -> listOf<Any?>(k, p, f, fc.value, sn) }
        planResult = combine(a, saved, minute) { l, sv, _ ->
            @Suppress("UNCHECKED_CAST")
            Inputs(l[0] as PlanKey, l[1] as PlanInput, l[2] as FlowDecision, l[3] as List<HourlyWx>?, l[4] as OsmSnapshot?, sv)
        }.mapLatest { compute(it) }.flowOn(Dispatchers.Default)
            .stateIn(viewModelScope, SharingStarted.Eagerly, null)

        reloadRoads()
    }

    /**
     * The clock and the weather refreshes. MainActivity runs this inside repeatOnLifecycle(STARTED), so it stops as soon
     * as the app leaves the screen and nothing wakes the phone or its radio in the background. Back on screen it
     * refreshes at once if the data has gone stale.
     */
    suspend fun keepFresh() {
        var metarTry = 0L
        var forecastTry = 0L
        var tafTry = 0L
        while (true) {
            _now.value = Instant.now()
            val t = System.currentTimeMillis()
            if (stale(_metar.value.at, METAR_EVERY_MS) && t - metarTry >= RETRY_MS) { metarTry = t; refreshMetar() }
            if (stale(_taf.value.at, TAF_EVERY_MS) && t - tafTry >= RETRY_MS) { tafTry = t; refreshTaf() }
            if (stale(_forecast.value.at, FORECAST_EVERY_MS) && t - forecastTry >= RETRY_MS) { forecastTry = t; refreshForecast() }
            delay(30_000)
        }
    }

    private fun stale(at: Instant?, maxAgeMs: Long) = at == null || System.currentTimeMillis() - at.toEpochMilli() >= maxAgeMs

    private companion object {
        const val METAR_EVERY_MS = 10 * 60_000L
        const val FORECAST_EVERY_MS = 60 * 60_000L
        const val TAF_EVERY_MS = 60 * 60_000L
        const val RETRY_MS = 60_000L
        const val GUESS_KEEP_MS = 4 * 60 * 60_000L
    }

    private class Inputs(
        val key: PlanKey, val input: PlanInput, val flowNow: FlowDecision,
        val forecast: List<HourlyWx>?, val snap: OsmSnapshot?, val saved: List<SavedSpot>,
    )

    // ---------------------------------------------------------------- settings & plan

    fun update(transform: (Settings) -> Settings) {
        viewModelScope.launch { repo.save(transform(settings.value)) }
    }

    fun setDate(d: LocalDate) = _plan.update { it.copy(date = d) }
    fun setSlot(s: SlotMode) = _plan.update { it.copy(slot = s) }
    fun setCustomMinutes(m: Int) = _plan.update { it.copy(customMinutes = m, slot = SlotMode.CUSTOM) }

    fun finishOnboarding() = update { it.copy(onboarded = true) }

    fun resetAll() {
        viewModelScope.launch { repo.resetAll() }
    }

    // ---------------------------------------------------------------- saved spots

    fun saveSpot(name: String, pos: LatLon, note: String = "") {
        viewModelScope.launch {
            savedStore.mutate { it + SavedSpot(UUID.randomUUID().toString(), name.ifBlank { "Spot" }, pos.lat, pos.lon, note, System.currentTimeMillis()) }
        }
    }

    fun deleteSpot(id: String) {
        viewModelScope.launch { savedStore.mutate { l -> l.filter { it.id != id } } }
    }

    /** Record what you saw on site: "" not checked, "ok" view confirmed, "blocked" view blocked. */
    fun markView(id: String, view: String) {
        viewModelScope.launch { savedStore.mutate { l -> l.map { if (it.id == id) it.copy(view = view) else it } } }
    }

    fun renameSpot(id: String, name: String, note: String) {
        viewModelScope.launch { savedStore.mutate { l -> l.map { if (it.id == id) it.copy(name = name.ifBlank { it.name }, note = note) else it } } }
    }

    // ---------------------------------------------------------------- live data

    fun refreshMetar() {
        if (_metar.value.busy) return
        viewModelScope.launch {
            _metar.update { it.copy(busy = true, error = null) }
            var last: Exception? = null
            // one quiet retry: mobile links often drop the first request
            for (attempt in 1..2) {
                try {
                    val m = Weather.parseMetar(Net.get(Weather.METAR_URL)) ?: error("No report for VOBL")
                    _metar.value = Fetched(m, Instant.now())
                    return@launch
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    last = e
                    if (attempt == 1) delay(2_000)
                }
            }
            val msg = if (last is java.io.IOException) "Can't reach the weather service right now." else last?.message ?: "Could not load the weather report."
            _metar.update { it.copy(busy = false, error = msg) }
        }
    }

    /** The airport forecast (TAF). It only refines the light outlook, so a failure is silent: the general forecast is used. */
    fun refreshTaf() {
        if (_taf.value.busy) return
        viewModelScope.launch {
            _taf.update { it.copy(busy = true) }
            try {
                val t = Weather.parseTaf(Net.get(Weather.TAF_URL)) ?: error("No forecast for VOBL")
                _taf.value = Fetched(t, Instant.now())
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _taf.update { it.copy(busy = false, error = e.message) }
            }
        }
    }

    fun refreshForecast() {
        if (_forecast.value.busy) return
        viewModelScope.launch {
            _forecast.update { it.copy(busy = true) }
            try {
                val l = Weather.parseForecast(Net.get(Weather.forecastUrl()))
                if (l.isEmpty()) error("Empty forecast")
                _forecast.value = Fetched(l, Instant.now())
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _forecast.update { it.copy(busy = false, error = e.message ?: "Could not load forecast") }
            }
        }
    }

    fun refreshTraffic() {
        if (_traffic.value.busy) return
        viewModelScope.launch {
            _traffic.update { it.copy(busy = true) }
            try {
                val url = "https://api.adsb.lol/v2/point/${Blr.arp.lat}/${Blr.arp.lon}/40"
                val list = Adsb.parse(Net.get(url))
                val moves = Traffic.classify(list)
                _traffic.value = Fetched(TrafficSnapshot(list, moves, Traffic.inferFlow(moves)), Instant.now())
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _traffic.update { it.copy(busy = false, error = e.message ?: "Could not load live traffic") }
            }
        }
    }

    // ---------------------------------------------------------------- world map

    private val _world = MutableStateFlow(WorldState())
    val world: StateFlow<WorldState> = _world.asStateFlow()
    val selectedHex = MutableStateFlow<String?>(null)
    val following = MutableStateFlow(false)
    private val _details = MutableStateFlow<AircraftDetails?>(null)
    val details: StateFlow<AircraftDetails?> = _details.asStateFlow()
    private val _trail = MutableStateFlow(TrailState())
    val trail: StateFlow<TrailState> = _trail.asStateFlow()
    private val _search = MutableStateFlow(SearchState())
    val search: StateFlow<SearchState> = _search.asStateFlow()

    private class View(val center: LatLon, val radiusNm: Int, val box: GeoBox)
    private class WorldFetch(val center: LatLon, val viewNm: Int, val refNm: Int, val wide: Boolean)

    private var viewport: View? = null
    private var fetchedFor: WorldFetch? = null
    private var lastWideMs = 0L
    private var worldJob: Job? = null
    private var searchJob: Job? = null
    private val routeCache = HashMap<String, WorldFeed.RouteLookup>()
    private val airframeCache = HashMap<String, AircraftInfo?>()

    /** Called (debounced) when the map moves. Only re-fetches when the view has really changed. */
    fun setViewport(center: LatLon, radiusNm: Int, box: GeoBox) {
        viewport = View(center, radiusNm, box)
        if (viewStale(viewport!!)) refreshWorld(viewChanged = true)
    }

    private fun viewStale(v: View): Boolean {
        val f = fetchedFor ?: return true
        val wide = v.radiusNm > Lookup.POINT_QUERY_MAX_NM
        val moved = Geo.distance(f.center, v.center) > f.refNm * 1852.0 * 0.25
        val resized = wide != f.wide || v.radiusNm > f.viewNm * 1.3 || v.radiusNm < f.viewNm * 0.6
        return moved || resized
    }

    /**
     * Reloads aircraft for the current map view. [force] is the manual refresh: it drops cached details,
     * restarts any request in flight and tries the other feed if the first one returns nothing.
     */
    fun refreshWorld(force: Boolean = false, viewChanged: Boolean = false) {
        if (_world.value.busy && !force && !viewChanged) return
        val v = viewport ?: View(Blr.arp, 60, GeoBox(Blr.arp.lat - 1, Blr.arp.lon - 1, Blr.arp.lat + 1, Blr.arp.lon + 1))
        val wide = v.radiusNm > Lookup.POINT_QUERY_MAX_NM
        if (wide && !force) {
            // OpenSky is limited to 400 credits a day without an account: keep wide refreshes sparse, the overlay extrapolates in between
            val gap = System.currentTimeMillis() - lastWideMs
            if (!(gap >= 45_000 || (viewStale(v) && gap >= 10_000))) return
        }
        if (force) { routeCache.clear(); airframeCache.clear() }
        worldJob?.cancel()
        worldJob = viewModelScope.launch {
            _world.update { it.copy(busy = true, error = null) }
            try {
                val nm = (v.radiusNm * 1.15).toInt().coerceIn(10, Lookup.POINT_QUERY_MAX_NM)
                var note: String? = null
                var area = if (wide) {
                    try {
                        WorldFeed.wide(v.box).also { lastWideMs = System.currentTimeMillis() }
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        note = "Wide-area feed unavailable (${e.message ?: "error"}), showing 250 nm around the centre"
                        WorldFeed.area(v.center, nm)
                    }
                } else WorldFeed.area(v.center, nm)
                // an empty answer is far more often a source hiccup than an empty sky: ask the other source before believing it
                if (area.aircraft.isEmpty() && !wide) {
                    runCatching { WorldFeed.area(v.center, nm, avoid = area.source) }.getOrNull()?.takeIf { it.aircraft.isNotEmpty() }?.let { area = it }
                }
                var list = area.aircraft
                // keep planes that went missing from this one response, for up to a minute, so they do not blink out
                val before = _world.value
                if (!wide && !viewChanged && before.at != null) {
                    list = Carry.merge(before.aircraft, (Instant.now().toEpochMilli() - before.at.toEpochMilli()) / 1000.0, list, v.box)
                }
                val sel = selectedHex.value
                if (sel != null && list.none { it.hex == sel }) {
                    runCatching { WorldFeed.find(QueryKind.HEX, sel) }.getOrNull()?.firstOrNull()?.let { list = list + it }
                }
                fetchedFor = WorldFetch(v.center, v.radiusNm, if (wide && note == null) v.radiusNm else nm, wide)
                _world.value = WorldState(list, Instant.now(), false, null, area.source, nm, wide && note == null, note)
                refreshGuess(before.aircraft.firstOrNull { it.hex == selectedHex.value })
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _world.update { it.copy(busy = false, error = e.message ?: "Could not load aircraft") }
            }
        }
    }

    fun select(hex: String?) {
        if (_trail.value.hex != hex) _trail.value = TrailState()
        selectedHex.value = hex
        if (hex == null) { _details.value = null; following.value = false; return }
        _details.value = AircraftDetails(hex)
        val ac = _world.value.aircraft.firstOrNull { it.hex == hex }
        viewModelScope.launch {
            // regional-feed aircraft have no type or registration: pull the full record for the one that was tapped
            if (ac != null && ac.type == null) {
                runCatching { WorldFeed.find(QueryKind.HEX, hex) }.getOrNull()?.firstOrNull { it.hex == hex && it.pos != null }?.let { full ->
                    _world.update { w -> w.copy(aircraft = w.aircraft.map { if (it.hex == hex) full else it }) }
                }
            }
            val now = _world.value.aircraft.firstOrNull { it.hex == hex } ?: ac
            val res = now?.let { routeFor(it) } ?: RouteResult(null, RouteStatus.NONE)
            val info = airframeFor(now?.reg ?: hex)
            val guess = if (res.route == null && now != null) guessRoute(now) else null
            if (selectedHex.value == hex) _details.value = AircraftDetails(hex, res.route, res.status, info, loading = false, guess = guess)
        }
    }

    private val airports: List<AirportRef> by lazy {
        runCatching { Airports.parse(getApplication<Application>().assets.open("airports.tsv").bufferedReader().use { it.readText() }) }.getOrDefault(emptyList())
    }

    /** What was worked out earlier for an aircraft, so an origin seen on take-off is still known at cruise. */
    private val guessMemory = HashMap<String, Pair<RouteInfo, Long>>()

    private fun guessRoute(ac: Aircraft, previous: Aircraft? = null): RouteInfo? {
        val trail = _trail.value.takeIf { it.hex == ac.hex && it.on }?.points.orEmpty()
        val fresh = RouteGuess.infer(ac, trail, airports, previous)
        val key = "${ac.hex}/${ac.callsign}"
        val nowMs = System.currentTimeMillis()
        val old = guessMemory[key]?.takeIf { nowMs - it.second < GUESS_KEEP_MS }?.first
        val merged = when {
            fresh == null -> old
            old == null -> fresh
            else -> fresh.copy(origin = fresh.origin ?: old.origin, destination = fresh.destination ?: old.destination)
                .takeIf { it.origin == null || it.origin?.code != it.destination?.code } ?: fresh
        }
        if (merged != null) guessMemory[key] = merged to nowMs
        return merged
    }

    /** Re-works the estimate for the selected aircraft as it moves or its trail arrives. Never replaces a scheduled route. */
    private fun refreshGuess(previous: Aircraft? = null) {
        val d = _details.value ?: return
        if (d.loading || d.route != null) return
        val ac = _world.value.aircraft.firstOrNull { it.hex == d.hex } ?: return
        val g = guessRoute(ac, previous)
        if (g != d.guess) _details.value = d.copy(guess = g)
    }

    fun toggleFollow() { following.value = !following.value }

    /** Show or hide where the selected aircraft has flown. Fetched on demand, never in the default view. */
    fun toggleTrail() {
        val hex = selectedHex.value ?: return
        if (_trail.value.on && _trail.value.hex == hex) { _trail.value = TrailState(); refreshGuess(); return }
        _trail.value = TrailState(hex = hex, on = true, busy = true)
        viewModelScope.launch {
            val result = try {
                val pts = Trail.parse(Net.get(Trail.url(hex), 25_000))
                if (pts.size < 2) TrailState(hex, on = true, error = "No flight history for this aircraft yet.")
                else TrailState(hex, on = true, points = pts)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val m = e.message.orEmpty()
                TrailState(hex, on = true, error = when {
                    m.contains("404") -> "No flight history for this aircraft yet."
                    m.contains("429") -> "The track service is busy. Try again in a minute."
                    e is java.io.IOException -> "Can't reach the track service right now."
                    else -> "Could not load the flight path."
                })
            }
            if (selectedHex.value == hex && _trail.value.on) { _trail.value = result; refreshGuess() }
        }
    }

    /** Route for an aircraft, only if it agrees with where the aircraft is and what it is doing. */
    suspend fun routeLookup(ac: Aircraft): RouteInfo? = routeFor(ac).route

    class RouteResult(val route: RouteInfo?, val status: RouteStatus)

    private suspend fun routeFor(ac: Aircraft): RouteResult {
        val cs = ac.callsign ?: return RouteResult(null, RouteStatus.NONE)
        val lookup = routeCache[cs] ?: try {
            // a failed lookup is not cached, so it is retried next time instead of reading as "no route"
            WorldFeed.routes(cs).also { if (!it.failed) routeCache[cs] = it }
        } catch (e: CancellationException) { throw e } catch (e: Exception) { return RouteResult(null, RouteStatus.UNAVAILABLE) }
        if (lookup.failed) return RouteResult(null, RouteStatus.UNAVAILABLE)
        if (lookup.candidates.isEmpty()) return RouteResult(null, RouteStatus.NONE)
        val leg = lookup.candidates.firstNotNullOfOrNull { Lookup.legFor(it, ac) }
        return if (leg != null) RouteResult(leg, RouteStatus.FOUND) else RouteResult(null, RouteStatus.CONTRADICTS)
    }

    private suspend fun airframeFor(key: String): AircraftInfo? {
        if (airframeCache.containsKey(key)) return airframeCache[key]
        return try {
            WorldFeed.airframe(key).also { airframeCache[key] = it }
        } catch (e: CancellationException) { throw e } catch (e: Exception) { null }
    }

    /** Looks an aircraft up by callsign, registration or Mode S hex, anywhere the feeds can see it. */
    fun searchAircraft(query: String) {
        val q = Lookup.normalise(query)
        val kinds = Lookup.queryKinds(q)
        if (kinds.isEmpty()) {
            _search.value = SearchState(query, message = "Type a callsign (AXB1066), registration (VT-BXD) or hex code (801607)")
            return
        }
        searchJob?.cancel()
        searchJob = viewModelScope.launch {
            _search.value = SearchState(query, busy = true)
            try {
                var found: List<Aircraft> = emptyList()
                for (k in kinds) {
                    found = WorldFeed.find(k, q).filter { it.pos != null }
                    if (found.isNotEmpty()) break
                }
                _search.value = SearchState(
                    query, results = found,
                    message = if (found.isEmpty()) "Nothing flying with that callsign, registration or hex right now. The feeds only see aircraft within ADS-B receiver coverage." else null,
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _search.value = SearchState(query, message = "Search failed: ${e.message ?: "network error"}. Try again.")
            }
        }
    }

    fun clearSearch() { searchJob?.cancel(); _search.value = SearchState() }

    /** Choose a search result: add it to the map data, select it and follow it. */
    fun pickAircraft(ac: Aircraft) {
        _world.update { it.copy(aircraft = it.aircraft.filterNot { a -> a.hex == ac.hex } + ac) }
        following.value = true
        select(ac.hex)
        clearSearch()
    }

    // ---------------------------------------------------------------- road data

    private var downloadJob: Job? = null

    fun reloadRoads() {
        viewModelScope.launch {
            val r = settings.value.radiusKm
            val (have, total) = osm.coverage(r)
            snapshot.value = osm.snapshot(r)
            _roads.update { it.copy(have = have, total = total, updatedMs = osm.lastUpdatedMs()) }
        }
    }

    fun downloadRoads(force: Boolean = false) {
        if (downloadJob?.isActive == true) return
        downloadJob = viewModelScope.launch {
            val radius = settings.value.radiusKm
            _roads.update { it.copy(busy = true, message = null, done = 0, todo = 0, failed = 0) }
            try {
                val p = osm.download(radius, force) { pr ->
                    _roads.update { it.copy(done = pr.done, todo = pr.total, failed = pr.failed) }
                }
                val (have, total) = osm.coverage(radius)
                snapshot.value = osm.snapshot(radius)
                _roads.update {
                    it.copy(
                        busy = false, have = have, total = total, updatedMs = osm.lastUpdatedMs(),
                        message = if (p.failed == 0) "Road data is up to date" else "${p.failed} part(s) could not be downloaded. Try again later.",
                    )
                }
            } catch (e: CancellationException) {
                _roads.update { it.copy(busy = false) }
                throw e
            } catch (e: Exception) {
                _roads.update { it.copy(busy = false, message = e.message ?: "Download failed") }
            }
        }
    }

    fun cancelDownload() {
        downloadJob?.cancel()
    }

    fun clearRoads() {
        downloadJob?.cancel()
        osm.clear()
        snapshot.value = null
        val (have, total) = osm.coverage(settings.value.radiusKm)
        _roads.value = RoadsState(have = have, total = total, message = "Downloaded road data removed. The built-in data stays.")
    }

    // ---------------------------------------------------------------- the planner

    private suspend fun compute(i: Inputs): PlanResult {
        val k = i.key
        val done = ArrayList<String>()
        fun step(label: String, fraction: Float, finished: String? = null) {
            if (finished != null) done.add(finished)
            _progress.value = PlanProgress(label, fraction, done.toList())
        }
        step("Working out the light", 0.05f)
        val zone = Blr.zone
        val nowI = Instant.now()
        val today = LocalDate.now(zone)
        fun dayOf(d: LocalDate) = Sun.day(d, zone, Blr.arp, k.goldenTop.toDouble())

        var date = i.input.date
        var day = dayOf(date)
        val golden = day.windows.filter { it.kind == Sun.Kind.GOLDEN_MORNING || it.kind == Sun.Kind.GOLDEN_EVENING }
        val window: Sun.Window? = when (i.input.slot) {
            SlotMode.NEXT ->
                if (date == today) {
                    golden.firstOrNull { it.end.isAfter(nowI) } ?: run {
                        date = today.plusDays(1); day = dayOf(date); day.window(Sun.Kind.GOLDEN_MORNING)
                    }
                } else day.window(Sun.Kind.GOLDEN_MORNING)
            SlotMode.MORNING -> day.window(Sun.Kind.GOLDEN_MORNING)
            SlotMode.EVENING -> day.window(Sun.Kind.GOLDEN_EVENING)
            SlotMode.CUSTOM -> null
        }
        val timeUsed: Instant = window?.mid()
            ?: ZonedDateTime.of(date, LocalTime.of(i.input.customMinutes / 60, i.input.customMinutes % 60), zone).toInstant()
        val sunTimes: List<Instant> = if (window != null) {
            val span = Duration.between(window.start, window.end)
            listOf(window.start.plus(span.multipliedBy(15).dividedBy(100)), window.mid(), window.end.minus(span.multipliedBy(15).dividedBy(100)))
        } else listOf(timeUsed.minusSeconds(600), timeUsed, timeUsed.plusSeconds(600))
        val sun = Sun.position(timeUsed, Blr.arp)
        step("Checking which runway is in use", 0.15f, "Sun and golden-hour times")

        // which way the airport will be running at that time
        val manual = when (k.flowMode) { FlowMode.EAST -> Flow.EAST; FlowMode.WEST -> Flow.WEST; FlowMode.AUTO -> null }
        var fromForecast = false
        val decision: FlowDecision = when {
            manual != null -> FlowPredictor.forecast(manual, null, null)
            abs(Duration.between(nowI, timeUsed).toMinutes()) <= 75 -> i.flowNow
            else -> {
                val wx = i.forecast?.let { Weather.nearest(it, timeUsed) }
                    ?.takeIf { abs(Duration.between(it.time, timeUsed).toHours()) <= 3 }
                if (wx != null) {
                    fromForecast = true
                    val call = FlowPredictor.fromWind(wx.windDir, wx.windKt, k.calmKt.toDouble())
                    FlowPredictor.forecast(null, call, "Forecast wind %03d° %d kt".format(wx.windDir.toInt(), wx.windKt.toInt()))
                } else i.flowNow.copy(note = "No forecast for that time; using the current flow")
            }
        }

        val sides = buildSet { if (k.north) add(Side.NORTH); if (k.south) add(Side.SOUTH) }
            .ifEmpty { setOf(Side.NORTH, Side.SOUTH) }
        step("Preparing places to stand", 0.25f, "Runway direction: ${decision.flow.label}")
        val wallM = k.wallFt * 0.3048
        val walls = i.snap?.takeIf { wallM > 0 && it.aerodrome.isNotEmpty() }?.let { Walls(it.aerodrome, wallM) }
        val req = ShotRequest(
            walls = walls,
            flow = decision.flow, sides = sides, shot = k.shot, light = k.light,
            lens = Lens("custom", k.lensMm.toDouble()), aircraft = AircraftDb.representative(k.cls), sunTimes = sunTimes,
        )

        val snap = i.snap
        val cands: List<Candidate> = if (snap != null) {
            val ck = listOf(snap, k.radiusKm, k.keepOutM, k.zoneM)
            if (candidateKey != ck) {
                candidateCache = Osm.candidates(snap, k.radiusKm * 1000.0, k.keepOutM.toDouble(), 80.0, zoneM = k.zoneM.toDouble())
                candidateKey = ck
            }
            candidateCache
        } else gridCache

        step(
            "Scoring places", 0.3f,
            "${cands.size} places to stand" + if (snap != null) " from road data" else " (open ground, no road data)",
        )
        // your on-site checks beat the model: spots near a "blocked" mark are dropped, near an "ok" mark trusted
        val marks = i.saved.filter { it.view == "ok" || it.view == "blocked" }
            .map { LatLon(it.lat, it.lon) to (it.view == "ok") }
        fun marked(c: Candidate): Candidate {
            if (marks.isEmpty()) return c
            val m = marks.firstOrNull { Geo.distance(it.first, c.pos) <= 80.0 } ?: return c
            return c.copy(viewOverride = m.second)
        }
        val scored = ArrayList<ScoredSpot>()
        for ((n, c) in cands.withIndex()) {
            if (n % 400 == 0) {
                currentCoroutineContext().ensureActive()
                _progress.value = PlanProgress(
                    "Scoring places · $n of ${cands.size}" + if (walls != null) " · checking the wall" else "",
                    0.3f + 0.6f * n / cands.size.coerceAtLeast(1), done.toList(),
                )
            }
            SpotEngine.evaluate(marked(c), req)?.let(scored::add)
        }
        step("Picking the best spots", 0.93f, "Scored ${scored.size} places")
        val dist: (Double) -> String = if (k.imperial) { m ->
            val ft = m * 3.28084
            if (ft < 2640) "${(ft / 10).roundToInt() * 10} ft" else "%.1f mi".format(m / 1609.344)
        } else { m -> if (m < 1000) "${(m / 10).roundToInt() * 10} m" else "%.1f km".format(m / 1000) }
        val spots = SpotEngine.select(scored, 8).map { it.copy(brief = SpotBrief.of(it, req, snap, wallM, dist)) }
        val savedScores = i.saved.associate { it.id to SpotEngine.evaluate(Candidate(LatLon(it.lat, it.lon), viewOverride = when (it.view) { "ok" -> true; "blocked" -> false; else -> null }), req) }

        val wx = i.forecast?.let { Weather.nearest(it, timeUsed) }?.takeIf { abs(Duration.between(it.time, timeUsed).toHours()) <= 2 }
        val el = sun.elevation
        val lightLabel = when {
            el < -8 -> "Dark"
            el < -4 -> "Blue hour"
            el < k.goldenTop -> "Golden hour"
            el < 15 -> "Soft light"
            else -> "Harsh light"
        }
        val notes = ArrayList<String>()
        if (snap == null) notes.add("No road data yet, so these are open-ground positions that may be inside the airport fence. Download road data in Settings for real, public places to stand.")
        if (walls != null) notes.add("Views assume a ${k.wallFt} ft boundary wall on flat ground, and flyovers about 5 m high. Buildings and trees are not modelled. Check on site and mark the result in Saved.")
        else if (wallM > 0) notes.add("The wall check needs road data (it uses the airport boundary). Download it in Settings.")
        if (decision.confidence == Confidence.LOW) notes.add("The runway direction is a weak call (light wind). Check the Now tab or set the flow by hand.")
        if (el < -8) notes.add("The sun is well below the horizon at this time.")
        if (spots.isEmpty()) notes.add("Nothing workable for this shot and lens inside the search radius. Try a longer lens, another shot or a wider search zone in Settings.")

        _progress.value = null
        return PlanResult(
            date = date, day = day, window = window, timeUsed = timeUsed, sun = sun, lightLabel = lightLabel,
            flow = decision, flowFromForecast = fromForecast, spots = spots, usingRoads = snap != null,
            candidateCount = cands.size, cloudPct = wx?.cloudPct, skyText = wx?.let { Weather.skyOutlook(it.cloudPct) },
            savedScores = savedScores, request = req, notes = notes,
        )
    }
}
