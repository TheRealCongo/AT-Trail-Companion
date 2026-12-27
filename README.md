# AT Companion

**A free Android app for hiking the Appalachian Trail: weather where you are and where you are headed, a storm
warning that works with no signal, every shelter and water source ahead, and the whole trail on an offline map.**

No account. No ads. No tracking. No subscription.

<p>
  <img src="docs/screens-classic/1-weather.png" width="230" alt="Weather screen: mile marker, alert, current conditions">
  <img src="docs/screens-classic/3-stops.png" width="230" alt="Stops screen: shelters, campsites, water and road crossings ahead">
  <img src="docs/screens-classic/4-map.png" width="230" alt="Offline map with the trail and a selected stop">
</p>

> **Status: new and not yet trail-tested.** Version 1.2 has been tested on an Android emulator, not yet on a
> real phone on the trail. Field testing starts in spring 2027. If you try it, please
> [tell us what you find](../../issues).

## Contents

- [What it does](#what-it-does)
- [Get the app](#get-the-app)
- [First run, before you lose signal](#first-run-before-you-lose-signal)
- [Using it on the trail](#using-it-on-the-trail)
- [Battery](#battery)
- [Privacy](#privacy)
- [Know the limits](#know-the-limits)
- [Questions](#questions)
- [Feedback](#feedback)
- [For developers](#for-developers)
- [Licence](#licence)
- [Credits](#credits)

## What it does

| | |
| --- | --- |
| **Weather for your mile** | Conditions now, the next 24 hours hour by hour, and seven days ahead, for your position on the trail. |
| **Weather up the trail** | The same forecast for 10, 20, 30 and 40 miles ahead, so you know what tomorrow's ridge is doing. |
| **Official alerts** | US National Weather Service warnings and advisories for your spot, with what to do. |
| **Hiker warnings** | Plain flags for what matters on foot: thunderstorms, dangerous cold, freezing rain, heavy snow or rain, strong gusts, heat. |
| **Storm warning with no signal** | Your phone's barometer watches for falling pressure while you are camped and warns you before bad weather arrives. |
| **Typical weather** | When the saved forecast runs out, it shows what this week usually brings at this part of the trail, from 2018 to 2025 records. |
| **Stops ahead and behind** | 2,243 stops with the distance to each: 278 shelters, 231 campsites, 469 road access points, 1,018 water sources and 247 towns. |
| **Offline map** | The whole trail, Georgia to Maine, 5 miles (8 km) to each side, with your position. One download, then it works in airplane mode. |
| **Northbound or southbound** | One switch. "Ahead" follows your direction. |
| **Light and dark** | Follows your phone's setting. |
| **Bugs and ideas** | A form inside the app sends your report straight to this page. No account needed. |

## Get the app

AT Companion is not on the Play Store. You install it from this page, which Android calls "sideloading".
It needs **Android 8 or newer** and about **300 MB** of free storage.

1. On your phone, open the [latest release](../../releases/latest) and download **`AT-Companion-1.2.apk`** (56 MB).
2. Open your **Files** app (Samsung: **My Files**), go to **Downloads** and tap the file.
3. If Android says the app is not allowed to install unknown apps, tap **Settings**, turn on **Allow from this source**, and go back.
4. Tap **Install**.
5. If Play Protect says it does not recognise the developer, tap **More details**, then **Install anyway**. That warning appears for any app from outside the Play Store.

Menu names vary a little between phone makers.

## First run, before you lose signal

Do this once at home or in town, on Wi-Fi:

<img src="docs/screens-classic/9-map-download.png" width="230" align="right" alt="The one-time offline map download on the Weather page">

1. Open the app and allow **Location** (While using the app, Precise), **Notifications** and **Physical activity**.
2. Wait until the Weather page says **Updated just now**. Your first forecast is now saved.
3. Tap **Download map** on the Weather page and keep the app open until the bar finishes. It is one download of
   146 MB. If it gets cut off, tap **Continue download** and it picks up where it stopped.

After that, the map and stops work with no signal at all. Until the map is downloaded, weather and stops still work
but the Map tab is empty, so do this before you leave town. On mobile data the app warns you first.

<br clear="right">

**Why each permission:** location finds your mile on the trail. Notifications deliver storm and alert warnings.
Physical activity reads the step counter, so the barometer can tell camping from climbing.

## Using it on the trail

<p>
  <img src="docs/screens-classic/2-weather-lower.png" width="230" alt="Hourly table, seven days, barometer and typical weather">
  <img src="docs/screens-classic/6-weather-dark.png" width="230" alt="Weather screen in dark mode">
  <img src="docs/screens-classic/5-settings.png" width="230" alt="Settings: direction and background tasks">
</p>

### Weather

- The top line is your trail mile and the nearest shelter, campsite or road.
- **Here / 10 / 20 / 30 / 40 mi** switches the whole page to that point up the trail.
- The pill under it shows **how old the forecast is**. Green dot: fresh. Amber dot: no signal lately, and it tells you since when.
- Orange cards are official alerts. Tap one for the advice.
- **Next 24 hours** gives a one-line summary, any hiker warnings, then the hours. Tap "more hours" for the full list.
- Forecasts are for the ground height shown as "Forecast point at ... ft". Exposed ridges run colder and windier.

### Barometer

Air pressure falls before most storms, and your phone can measure it with no signal. But climbing changes
pressure far faster than weather does, so the app only trusts a trend **after about an hour in one place**:
at camp, in a shelter, on a long break.

| Shows | Means |
| --- | --- |
| **Calm** | Steady or rising. No change signalled. |
| **Watch** | Falling. Weather often worsens within about 12 hours. |
| **Warn** | Falling fast. Rain or strong wind is likely within hours. You also get a notification. |

Not every phone has a pressure sensor. If yours does not, the card says so.

### Stops

- **Ahead / Behind** and the icon row filter the list. Distances are trail miles from where you are.
- Tap a stop to see it on the map.

### Map

- Red line: the trail. Dots: stops. Blue dot: you.
- The round buttons find you and zoom. Tap a dot for its details.

### Bugs and ideas

<img src="docs/screens-classic/8-report.png" width="230" align="right" alt="The Bugs and ideas form">

Tap the gear, then **Report a bug or send an idea**. Write what happened or what you would like, and send. It needs
no account and lands on this project's [public issue list](../../issues), where you can follow it.

The form shows exactly what goes along with your words: app version, Android version, phone model, direction, and
whether the map and barometer are there. Your trail mile is sent **only if you switch it on**. Leave out anything
private, because the page is public.

<br clear="right">

## Battery

Built for people who charge once every few days.

- **GPS runs only while the app is on screen.** Never in the background.
- In the background it does two small things, and **Settings can turn either one off**:
  - a 2 second barometer reading every 15 minutes,
  - a forecast refresh about once an hour, only when there is a connection.
- No always-on service, no animations.

Our estimate for the barometer readings is 0.1 to 0.2% of a battery per day. That is a calculation, not yet a
measurement on a real phone.

If your phone's battery saver stops the storm warnings, set the app to **Unrestricted** under
Settings → Apps → AT Companion → Battery. Samsung phones are the most likely to need this.

## Privacy

- No account, no ads, no analytics, and no server of ours. We never see your data.
- To get weather, the app sends **your coordinates** (and the points up the trail) to
  [Open-Meteo](https://open-meteo.com/) and the [US National Weather Service](https://www.weather.gov/).
- The offline map is downloaded once from GitHub. A report you send with the form goes to this project's public
  issue list, with the details the form shows you. Nothing else leaves the phone.
- Your last position, saved forecast and pressure log stay on the phone and are deleted when you uninstall.

## Know the limits

**This app is an aid, not a substitute for a map, a guidebook, good judgment and the right gear.**

- **Water is incomplete and unverified.** Water sources come from OpenStreetMap springs and creek crossings.
  Some stretches of 18 to 27 miles show none even though water exists, and a listed creek can be dry. Do not
  plan water from this app alone.
- **Miles run slightly short of guidebook miles.** The app measures 2,162 miles on the map against the official
  figure of about 2,190, so its mile numbers drift up to about 1.5% from your guide.
- **A forecast is not a guarantee**, and mountain weather turns fast. A barometer warning can miss a storm, and
  calm pressure does not promise a dry night.
- **No terrain on the map yet.** It shows roads, water and woodland, but no contour lines or elevation.
- **No hiker comments or live conditions.** It will not tell you whether a spring is running today.
- **Weather alerts cover the United States only**, which is the whole trail.
- Background forecasts use the position from the last time you opened the app.

## Questions

**Is there an iPhone version?** No. Android only for now.

**Does it replace FarOut or a guidebook?** No. Those have verified water reports, hostels and hiker comments.
This adds trail-aware weather and a barometer warning, and costs nothing.

**Why does it download a map on first run?** The offline map of the whole trail is 146 MB. Keeping it out of the
app makes the app small and lets app updates skip it.

**Does it work in airplane mode?** The map, stops, barometer and typical weather do. The forecast and alerts
show the last saved copy, with its age, until you get signal again.

**How do I update?** Download the newer APK from this page and install it over the old one. Your saved data stays.

## Feedback

Trail reports make this better: a wrong or missing stop, a forecast that was badly off, battery numbers from a real
phone, or anything confusing. Use **Bugs and ideas** inside the app, or [open an issue](../../issues) here.

This project is not affiliated with the Appalachian Trail Conservancy, the National Park Service or any
guide app.

## For developers

Kotlin and Jetpack Compose, MapLibre Native for the map, no backend. Minimum Android 8 (API 26), target API 35.

### Build

Needs Java 17 and the Android SDK (platform 35, build-tools 35).

1. Put the SDK path in `local.properties`: `sdk.dir=C\:\\path\\to\\Android-SDK`
2. Build:

       ./gradlew assembleRelease

The APK lands in `app/build/outputs/apk/release/`. Without a `keystore.properties` file
(`storeFile`, `storePassword`, `keyAlias`, `keyPassword`) the release build is unsigned; use
`./gradlew assembleDebug` for a build you can install straight away. A build signed with a different key will
not install over an official release.

The offline map is not in the app or in git. The app downloads `at.pmtiles` from the
[`map-1` release](../../releases/tag/map-1) on first run; its address, size and SHA-256 are in `MapScreen.kt` and
`app/build.gradle.kts`. Debug builds fetch the map and send reports to `tools/test/fake_server.mjs` on the
development PC instead (`node tools/test/fake_server.mjs data/map/at.pmtiles`).

### Where things are

| File | Holds |
| --- | --- |
| `app/src/main/java/.../MainActivity.kt` | Activity, GPS while on screen, app state |
| `Ui.kt` | All screens and the look |
| `MapScreen.kt` | Offline map (MapLibre, PMTiles) and its one-time download |
| `Report.kt` | The Bugs and ideas form |
| `relay/` | The small Cloudflare Worker that turns a report into a GitHub issue (see its README) |
| `Weather.kt` | Forecast and alert fetching, summaries, hiker warnings |
| `Background.kt` | Barometer log and trend, hourly refresh job, notifications |
| `Trail.kt` | Trail line, mile projection, stops, weekly climate |

### Rebuilding the bundled data

Only needed to refresh the data. Run from the project folder, in this order; each writes into
`app/src/main/assets`, except the map, which goes to `data/map/` and is uploaded to a release. Needs Python 3 with `shapely` and `numpy`, Node.js for the map style, and the
[`pmtiles`](https://docs.protomaps.com/pmtiles/cli) tool.

| Script | Makes | Source |
| --- | --- | --- |
| `tools/fetch_raw.py` | `data/raw/*.geojson` | National Park Service and Appalachian Trail Conservancy centerline and facilities |
| `tools/build_trail.py` | `trail.bin` (line and mileage) | the centerline, stitched Springer to Katahdin |
| `tools/build_stops.py` | `stops.json` | official shelters, campsites and parking; springs, taps, creek crossings and towns from OpenStreetMap (about 20 minutes) |
| `tools/build_climate.py` | `climate.json` | Open-Meteo archive, 2018 to 2025, a point every 30 miles (about 80 minutes) |
| `tools/build_corridor.py 8` then `pmtiles extract` | `at.pmtiles` | Protomaps daily OpenStreetMap build, 8 km each side, zoom 0 to 15 |
| `tools/style/make_style.mjs` | `style.json` | Protomaps basemap layers in the app's colours (`npm install` first) |

Map extract command:

    pmtiles extract https://build.protomaps.com/<date>.pmtiles data/map/at.pmtiles --region=data/build/corridor_8.geojson --maxzoom=15

### How it behaves

- GPS only while the app is on screen. The last position is saved and used by background refreshes.
- Forecast: Open-Meteo, seven days hourly, for the position and 10/20/30/40 miles ahead. Refreshed when the app
  opens and about hourly in the background, only while connected.
- Barometer: one 2 second reading every 15 minutes. A trend only counts while the phone stays in one place
  (few steps, no fast pressure jumps).
- With no signal: the saved forecast with its age, then weekly climate normals once it runs out.

`CHANGES.md` is the change log.

## Licence

AT Companion is free software under the [GNU General Public License, version 3](LICENSE). You may use, study, share
and change it; if you pass on a changed version, it must stay under the same licence with its source available.
The bundled data keeps the licences of its sources, listed below.

## Credits

- Forecast and climate history: [Open-Meteo](https://open-meteo.com/) (CC BY 4.0). Its free service is for non-commercial use.
- Alerts: [US National Weather Service](https://www.weather.gov/).
- Trail, shelters, campsites and parking: National Park Service and Appalachian Trail Conservancy open data.
- Map, water sources and towns: © [OpenStreetMap](https://www.openstreetmap.org/copyright) contributors (ODbL).
- Map tiles, style, fonts (SIL Open Font License) and icons: [Protomaps](https://protomaps.com/).
- Map engine: [MapLibre Native](https://maplibre.org/) (BSD).
