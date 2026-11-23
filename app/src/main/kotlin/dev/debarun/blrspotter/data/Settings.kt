package dev.debarun.blrspotter.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dev.debarun.blrspotter.core.AircraftClass
import dev.debarun.blrspotter.core.LightPref
import dev.debarun.blrspotter.core.Shot
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

enum class ThemeMode(val label: String) { SYSTEM("System"), LIGHT("Light"), DARK("Dark"), BLACK("Black") }
enum class MapStyle(val label: String) { AUTO("Auto"), STANDARD("Standard"), LIGHT("Light"), DARK("Dark") }
enum class FlowMode(val label: String) { AUTO("Auto"), EAST("East · 09"), WEST("West · 27") }
enum class SlotMode(val label: String) { NEXT("Next golden"), MORNING("Morning"), EVENING("Evening"), CUSTOM("Custom") }
enum class AltUnit(val label: String) { FEET("Feet"), METRES("Metres") }
enum class DistUnit(val label: String) { METRIC("Metric"), IMPERIAL("Imperial") }

data class Settings(
    val loaded: Boolean = false,
    val onboarded: Boolean = false,
    // appearance
    val theme: ThemeMode = ThemeMode.SYSTEM,
    val dynamicColor: Boolean = false,
    val clock24: Boolean = false,
    val altUnit: AltUnit = AltUnit.FEET,
    val distUnit: DistUnit = DistUnit.METRIC,
    // photography
    val lensMm: Float = 111f,
    val goldenTop: Int = 6,
    val radiusKm: Int = 7,
    val keepOutM: Int = 300,
    /** Planner only suggests places this close to a runway, metres. */
    val zoneM: Int = 1000,
    /** Assumed height of the airport boundary wall in feet; 0 turns the sight-line check off. */
    val wallFt: Int = 13,
    // live data
    val autoRefresh: Boolean = true,
    val pollSec: Int = 15,
    val calmKt: Int = 4,
    // map
    val mapStyle: MapStyle = MapStyle.AUTO,
    val showCorridors: Boolean = true,
    val showSunRay: Boolean = true,
    val showTraffic: Boolean = true,
    // plan defaults, remembered between launches
    val flowMode: FlowMode = FlowMode.AUTO,
    val shot: Shot = Shot.HEAD_ON_APPROACH,
    val light: LightPref = LightPref.FRONT,
    val aircraftClass: AircraftClass = AircraftClass.NARROWBODY,
    val sideNorth: Boolean = true,
    val sideSouth: Boolean = true,
)

private val Context.store: DataStore<Preferences> by preferencesDataStore(name = "settings")

private inline fun <reified E : Enum<E>> String?.toEnum(default: E): E =
    enumValues<E>().firstOrNull { it.name == this } ?: default

class SettingsRepo(private val ctx: Context) {
    private object K {
        val onboarded = booleanPreferencesKey("onboarded")
        val theme = stringPreferencesKey("theme")
        val dynamic = booleanPreferencesKey("dynamic")
        val clock24 = booleanPreferencesKey("clock24")
        val alt = stringPreferencesKey("alt")
        val dist = stringPreferencesKey("dist")
        val lens = floatPreferencesKey("lens")
        val golden = intPreferencesKey("golden")
        val radius = intPreferencesKey("radius")
        val keepOut = intPreferencesKey("keepout")
        val zone = intPreferencesKey("zone_m")
        val wallFt = intPreferencesKey("wall_ft")
        val auto = booleanPreferencesKey("auto")
        val poll = intPreferencesKey("poll")
        val calm = intPreferencesKey("calm")
        val map = stringPreferencesKey("map")
        val corridors = booleanPreferencesKey("corridors")
        val sunRay = booleanPreferencesKey("sunray")
        val traffic = booleanPreferencesKey("traffic")
        val flow = stringPreferencesKey("flow")
        val shot = stringPreferencesKey("shot")
        val light = stringPreferencesKey("light")
        val cls = stringPreferencesKey("cls")
        val north = booleanPreferencesKey("north")
        val south = booleanPreferencesKey("south")
    }

    val flow: Flow<Settings> = ctx.store.data.map { p ->
        val d = Settings()
        Settings(
            loaded = true,
            onboarded = p[K.onboarded] ?: d.onboarded,
            theme = p[K.theme].toEnum(d.theme),
            dynamicColor = p[K.dynamic] ?: d.dynamicColor,
            clock24 = p[K.clock24] ?: d.clock24,
            altUnit = p[K.alt].toEnum(d.altUnit),
            distUnit = p[K.dist].toEnum(d.distUnit),
            lensMm = p[K.lens] ?: d.lensMm,
            goldenTop = p[K.golden] ?: d.goldenTop,
            radiusKm = p[K.radius] ?: d.radiusKm,
            keepOutM = p[K.keepOut] ?: d.keepOutM,
            zoneM = p[K.zone] ?: d.zoneM,
            wallFt = p[K.wallFt] ?: d.wallFt,
            autoRefresh = p[K.auto] ?: d.autoRefresh,
            pollSec = p[K.poll] ?: d.pollSec,
            calmKt = p[K.calm] ?: d.calmKt,
            mapStyle = p[K.map].toEnum(d.mapStyle),
            showCorridors = p[K.corridors] ?: d.showCorridors,
            showSunRay = p[K.sunRay] ?: d.showSunRay,
            showTraffic = p[K.traffic] ?: d.showTraffic,
            flowMode = p[K.flow].toEnum(d.flowMode),
            shot = p[K.shot].toEnum(d.shot),
            light = p[K.light].toEnum(d.light),
            aircraftClass = p[K.cls].toEnum(d.aircraftClass),
            sideNorth = p[K.north] ?: d.sideNorth,
            sideSouth = p[K.south] ?: d.sideSouth,
        )
    }

    suspend fun save(s: Settings) {
        ctx.store.edit { p ->
            p[K.onboarded] = s.onboarded
            p[K.theme] = s.theme.name
            p[K.dynamic] = s.dynamicColor
            p[K.clock24] = s.clock24
            p[K.alt] = s.altUnit.name
            p[K.dist] = s.distUnit.name
            p[K.lens] = s.lensMm
            p[K.golden] = s.goldenTop
            p[K.radius] = s.radiusKm
            p[K.keepOut] = s.keepOutM
            p[K.zone] = s.zoneM
            p[K.wallFt] = s.wallFt
            p[K.auto] = s.autoRefresh
            p[K.poll] = s.pollSec
            p[K.calm] = s.calmKt
            p[K.map] = s.mapStyle.name
            p[K.corridors] = s.showCorridors
            p[K.sunRay] = s.showSunRay
            p[K.traffic] = s.showTraffic
            p[K.flow] = s.flowMode.name
            p[K.shot] = s.shot.name
            p[K.light] = s.light.name
            p[K.cls] = s.aircraftClass.name
            p[K.north] = s.sideNorth
            p[K.south] = s.sideSouth
        }
    }

    suspend fun resetAll() {
        ctx.store.edit { it.clear() }
    }
}
