<p align="center"><img src="docs/img/banner.png" alt="BLR Spotter: know which side of the airport to stand on" width="100%"></p>

<h1 align="center">BLR Spotter</h1>

<p align="center"><b>Where to stand at Bengaluru airport (VOBL / BLR) for the aircraft and the light you want.</b></p>

<p align="center">
<a href="https://debarun1234.github.io/AvPhoto-ATC-Guide/">Website</a> &nbsp;|&nbsp;
<a href="https://debarun1234.github.io/AvPhoto-ATC-Guide/#pro">Help set the Pro price</a> &nbsp;|&nbsp;
<a href="https://debarun1234.github.io/AvPhoto-ATC-Guide/privacy.html">Privacy policy</a> &nbsp;|&nbsp;
<a href="https://debarun1234.github.io/AvPhoto-ATC-Guide/terms.html">Terms</a>
</p>

An Android app for aircraft photographers. Pick a shot, a date and a time. The app tells you which runway is in use, where the sun and the cloud will be, and ranks real public roads around the airport for that shot with your lens.

Made by [Debarun Ghosh](https://github.com/debarun1234), an aviation enthusiast from Bangalore who shoots with a Canon EOS R6 Mark III. Built and run on a Galaxy S25 Ultra. Works on Android 8.0 and newer.

<table>
<tr>
<td width="25%"><img src="docs/img/now.jpg" alt="The Now screen: today's light, the runway in use and the best place to stand"></td>
<td width="25%"><img src="docs/img/plan.jpg" alt="The Plan screen: ranked places to stand for a chosen shot"></td>
<td width="25%"><img src="docs/img/map.jpg" alt="The Map screen: live aircraft and spots around the airport"></td>
<td width="25%"><img src="docs/img/flight.jpg" alt="A tapped aircraft with its route, altitude, speed and trail"></td>
</tr>
<tr align="center">
<td>Now</td><td>Plan</td><td>Map</td><td>Tap a plane</td>
</tr>
</table>

## Core features

**Light, judged by the weather**
- Sun position and golden hour are calculated on the phone for any date. Golden hour is the sun between -4 and +6 degrees (the top is adjustable). Blue hour is -8 to -4.
- The home screen describes the light as it really is: golden hour, overcast, broken cloud, rain, fog, thunderstorm, midday sun or night. Overcast removes golden light; cloud and rain have their own calls.
- Sky data comes from the airport weather report (METAR) for now, the airport forecast (TAF) for the next hours, and the Open-Meteo forecast beyond that. Each line says which source it used.

**Runway in use**
- East flow is runway 09 (aircraft head east) and west flow is runway 27. Aircraft land and take off into the wind, so the flow follows the wind and not a fixed clock.
- Decision order: manual override, live ADS-B traffic, airport METAR, default. Future times use the wind forecast. When the wind is calm the app says it is unsure instead of guessing.

**Spot finder**
- Candidates are public roads from OpenStreetMap, outside the airport boundary and a keep-out distance from runways and taxiways.
- Five shots: head-on approach, low final, touchdown, rotation and climb-out. Each spot is scored on light, viewing angle, aircraft size in frame for your lens, and ease of access.
- Save spots, and hand a spot to your navigation app.

**Live aircraft**
- A map of moving aircraft for any area, with runways, flight paths, the sun ray and ranked spots.
- Tap an aircraft for type, registration, route, altitude and speed. Search by callsign, registration or hex code.
- Flight trails show the current flight only, coloured by altitude.
- When no schedule lists a callsign, the app works out an airport from the aircraft's own climb, descent or take-off roll and labels it as an estimate.
- The home screen lists the next arrivals with their time to touchdown.

**Private and light on the battery**
- No account, no analytics, no ads. Location is optional and stays on the phone.
- Nothing runs in the background. Refreshing stops when you leave the app.
- A snapshot of OpenStreetMap roads within about 10 km of the airport is built in, so planning works without downloading anything.

## FAQ

**Is it free?** Yes. A paid Pro version is planned (see below), but nothing is on sale yet.

**Does it need an account or internet?** No account. Sun and golden hour work offline, and so do the built-in roads. Live aircraft, weather and extra road data need internet.

**Why does an aircraft have no route?** Origin and destination are not part of ADS-B. They come from schedule tables that do not list special callsigns. For those the app shows a labelled estimate once the aircraft is climbing out, on approach or rolling for take-off.

**Can a route be wrong?** Yes. A route is the scheduled route for that callsign. It is shown only when it fits where the aircraft is and which way it is heading, but diversions, swapped aircraft and reused callsigns can still differ from the real flight.

**Why does a trail start partway along the route?** Trails come from the free OpenSky Network, whose coverage over India is partial. A trail starts where its first position was received.

**Why do aircraft sometimes disappear?** The live feeds are run by volunteers and now and then return nothing. The app tries a second source and keeps an aircraft for up to a minute if one response misses it.

**How accurate is the runway call?** Good with live traffic or a recent METAR, weaker from a forecast, and ATC always has the final say.

**Why is golden hour sometimes "no golden light"?** Because the airport's cloud report says broken or overcast sky. The app tells you what to expect instead.

**Does it work at other airports?** Not yet. See the plan below.

## Limits

- OpenStreetMap does not know about walls, fences, trees or ground height. Check every spot on site. A phone camera makes aircraft small: 500 to 1000 m from the flight path is the practical range at 5x.
- ADS-B coverage is community based and has gaps.
- A METAR describes now and a TAF covers a few hours. For later hours the app falls back to a general forecast and says so.
- Aircraft dimensions are approximate manufacturer figures.
- Not for navigation or flight operations.

## Plan

No dates. These are ideas, in rough order.

- **Publish** on Google Play, with a public privacy page.
- **Pro version.** Flight-plan data would give origin and destination for every flight and the full trail from take-off. Nothing is on sale. The Pro banner in Settings opens the Pro section of the project website, where people can join a waitlist with their email and say what they would pay. The page shows a live count of sign-ups; emails stay in a private Google Sheet. Pro needs a small server for the data key and for checking subscriptions, and the data provider's licence has to allow a paid app.
- **Other airports and cities.** The same method works wherever the runway layout, wind and sun decide the spot.
- **More light calls and alerts**, such as telling you when a golden hour is worth the trip.
- **On-device assistance** that runs on the phone's chip. Not started.

## Project layout

| Module | Contents |
| --- | --- |
| `core` | Pure Kotlin/JVM: geometry, sun, light and weather, runway flow, ADS-B, route estimate, OSM parsing, spot scoring. 84 unit tests, no Android SDK needed. |
| `app` | Jetpack Compose (Material 3) screens, DataStore, networking, osmdroid map. |
| `docs` | The project website (GitHub Pages): home page, Pro waitlist, privacy policy and terms. Plain HTML and CSS, no build step, fonts served from the site. |
| `tools` | `waitlist-apps-script.gs` is the Google Apps Script behind the Pro waitlist form and counter. |

### Website

In the repo settings, set Pages to deploy from the `main` branch and the `/docs` folder. The site appears at https://debarun1234.github.io/AvPhoto-ATC-Guide/. For the Pro waitlist, follow the steps at the top of `tools/waitlist-apps-script.gs` (a Google Sheet plus a web app deployment), then paste the web app URL into `docs/config.js`. Until then the form shows "Sign-up opens soon".

## Build

Needs JDK 17 or newer, the Android SDK (platform 36) and an Android Studio that supports AGP 9.5.

```
./gradlew :core:test          # unit tests
./gradlew :app:assembleDebug  # needs the Android SDK
```

Or open the folder in Android Studio and run it on a device. The release build type is signed with the debug key so it installs without setup. Replace that key for anything you distribute.

## Data sources

No API keys are needed.

| Source | Used for | Licence |
| --- | --- | --- |
| OpenStreetMap, Overpass API and map tiles | Roads, runways, airport boundary, map background | ODbL, © OpenStreetMap contributors |
| adsb.lol, adsb.fi | Live aircraft | Open data, fair use |
| OpenSky Network | Flight trails, zoomed-out traffic (anonymous use is limited, so wide views refresh about every 45 s) | Free community API |
| adsbdb.com, adsb.lol standing data | Scheduled routes, aircraft details | Free API, fair use |
| NOAA Aviation Weather Center | METAR and TAF for VOBL | US government data |
| Open-Meteo | Wind and cloud forecast | CC BY 4.0 |
| osmdroid, AndroidX, Jetpack Compose | Map engine, framework | Apache 2.0 |

Flightradar24 is not used: its API is paid and keyed. Routes are checked against the aircraft's position and climb or descent and hidden if they contradict it.

## Safety

Photography near airports can be restricted. Stay on public land, follow airport security and police instructions, never fly a drone near an airport, and do not block roads or farm access.

Unofficial and not affiliated with BIAL, AAI or any airline.
