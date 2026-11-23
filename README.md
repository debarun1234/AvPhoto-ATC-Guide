# BLR Spotter

Android app that tells you which side of Bengaluru airport (VOBL / BLR) to stand on for the aircraft and the light you want.

Pick a shot (nose-on approach, touchdown, rotation, climb-out), a date and a time slot. The app works out the runway flow, the sun position and ranks real public roads around the airport for that shot with your lens.

Built for a Galaxy S25 Ultra but runs on any Android 8.0+ phone.

## What it does

- **Sun and golden hour** calculated on-device (NOAA/Meeus) for any date. Golden hour is -4° to a configurable elevation (default +6°). Blue hour is -8° to -4°.
- **Runway flow** (east = RWY 09, west = RWY 27). Aircraft land and take off into the wind, so flow follows the wind, not a fixed 12-hour clock. Decision order: manual override, live ADS-B traffic, airport METAR, then default. Future times use the Open-Meteo wind forecast. When wind is calm the app says it is unsure instead of guessing.
- **Spot finder**: public roads from OpenStreetMap (service and track roads excluded, airport boundary and a configurable keep-out from runways and taxiways applied), scored on light, viewing angle, size in frame for your lens and ease of access.
- **Live**: aircraft from adsb.lol classified as arriving or departing per runway, with route when known.
- **Map**: live moving aircraft for the area on screen (any part of the world), tap for type, registration, route, altitude and speed, search by callsign, registration or hex, and a refresh button that re-queries the feeds. Zoomed in (up to 250 nm across) it uses adsb.lol with full type, registration and vertical rate; zoomed out it loads the whole visible region from OpenSky, and tapping an aircraft fetches its full record.
- **Map** (osmdroid): runways, flight paths, sun ray, ranked spots, saved spots, live aircraft.
- Saved spots, turn-by-turn hand-off to your navigation app, welcome flow, settings (theme, units, lens, search zone, keep-out, polling, map layers), about screen.

## Project layout

| Module | Contents |
| --- | --- |
| `core` | Pure Kotlin/JVM: geometry, sun, flow prediction, ADS-B classification, METAR/forecast parsing, OSM parsing, spot scoring. Unit tested. |
| `app` | Jetpack Compose (Material 3) UI, DataStore, networking, osmdroid map. |

## Build

Requirements: JDK 17+, Android SDK (platform 36), Android Studio recent enough for AGP 9.5.

```
./gradlew :core:test          # unit tests, no Android SDK needed
./gradlew :app:assembleDebug  # needs the Android SDK
```

Or open the folder in Android Studio and run on a device. The release build type is signed with the debug key so it installs without extra setup. Replace that for anything you distribute.

## Data sources

OpenStreetMap (ODbL, © OpenStreetMap contributors): a snapshot of roads, airfield outline and village names within about 10 km of the airport is bundled in `app/src/main/assets/osm` (taken 23 Nov 2026), and newer data can be downloaded via Overpass in Settings, adsb.lol (ODbL) with adsb.fi as fallback, OpenSky Network (zoomed-out regional views; anonymous use is limited to 400 credits a day, so wide views refresh about every 45 s), adsb.lol standing data and adsbdb.com (routes; airframe lookup), NOAA Aviation Weather Center, Open-Meteo (CC BY 4.0), CARTO tiles, osmdroid. No API keys needed. Flightradar24 is not used: its API is paid and keyed. Routes are schedule-based and may differ from the actual flight, so each one is checked against the aircraft's position and climb/descent and hidden if it contradicts them; ADS-B coverage has gaps. No analytics. Location is optional and stays on the device.

## Status and limits

- `:core` has 19 passing unit tests. The sun code was checked against an independent library (within 0.3° / 2 min). The OSM fetch and parse path was smoke-tested against live Overpass data.
- The Android UI in `:app` was written without an Android SDK available and **has not been compiled or run yet**. Expect a few compile fixes on first build.
- No on-device AI yet. Everything is deterministic geometry and live data.
- ADS-B coverage is community-based and can have gaps. ATC has the final say on runway in use.
- OSM does not know about walls, fences, trees or ground height. Check every spot on site. Aircraft in frame are small on a phone: 500 to 1000 m from the flight path is the practical range at 5x.
- Aircraft dimensions are approximate manufacturer figures.

## Safety

Photography near airports can be restricted. Stay on public land, follow airport security and police instructions, never fly a drone near an airport, and do not block roads or farm access.

Not for navigation or flight operations. Not affiliated with BIAL, AAI or any airline.
