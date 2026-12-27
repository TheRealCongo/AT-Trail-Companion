# Changes

## 2026-12-26
- Project created: app code, data build scripts, bundled trail, stops, climate normals and offline map.
- Build tools installed beside the project in `..\Android-SDK` (SDK platform 35, build tools, Gradle 8.11.1,
  pmtiles 1.31.2, emulator). To undo: delete that folder.
- Version 1.0 built: `AT-Companion-1.0.apk` (signed with `release.jks`). Tested on a hidden emulator (Android 15):
  forecast, alerts, stops, offline map, barometer warning, no-network state, dark mode, first run.
- Fixed before release: map labels stalled on missing font ranges (all ranges now bundled); a forecast fetched for
  the old position was shown as current after a large move (a GPS fix more than 3 miles away now refreshes it).
- Not yet run on a real phone: GPS on trail, barometer and step sensor hardware, battery use over a day.

## 2026-12-26 Version 1.1: "Classic Trail" look (approved by Congo)

Files: `app/.../Ui.kt` (new: all screens and the look), `MainActivity.kt` (now only the activity and app state),
`MapScreen.kt`, `Trail.kt` (stop icons), `tools/style/make_style.mjs` and `app/src/main/assets/style.json` (map colours).

- Look: parchment and forest green, drawn ridge-and-pines header, rounded cards, pill switches. Light and dark.
- Weather: one-row place picker, status pill with Refresh, amber alert cards, six hours shown with "more hours",
  seven-day strip. Stops: Ahead/Behind pill and icon filters. Map: find-me and zoom buttons, stop card at the bottom.
  Settings: a full page instead of a dialog.
- Old to new values: barometer shown in inHg (was hPa); stop icons shelter house, camp tent, road car (were tent,
  camping, P sign); map ground `#e2dfda` to `#ece3c9`, woods `#d0ded0`/`#a0d9a0` to `#d3dfbc`/`#c6d7ac`, water `#80deea` to `#8fc4d6`.
- Fixed on the way: a forecast refresh asked for while one was running was dropped (now runs after it); GPS fixes
  were ordered by comparing the GPS clock with the phone clock (now by the phone's uptime clock).
- Tested on the hidden emulator (Android 15), light and dark: all four screens, alert, stale forecast plus a
  1,000 mile move, clock set 45 min ahead. Screenshots in `docs/screens-classic/`. Not yet on a real phone.
- Undo: copy the five files in `backup/ui-1.0/` back over their originals, delete `Ui.kt`, rebuild.
- Released as `AT-Companion-1.1.apk` (versionCode 2, same signing key, installs over 1.0). Removed after approval:
  `AT-Companion-1.0.apk` and the rejected flat mockup `docs/mockup/`. `docs/screens/` holds the 1.0 look, for the UI brief only.

## 2026-12-27 Version 1.2: public release

Files: `MapScreen.kt`, `Ui.kt`, `MainActivity.kt`, `Report.kt` (new), `app/build.gradle.kts`, `AndroidManifest.xml`,
`relay/` (new), `tools/test/fake_server.mjs` (new), `README.md`, `LICENSE` (new), `.gitignore`.

- Offline map: no longer inside the app. Downloaded once on first run from the `map-1` release (146 MB), with a prompt
  on the Weather page and the Map tab, a progress bar, continue after a cut-off, a size and SHA-256 check, and a warning
  on mobile data. Old: map in the APK (209 MB app, map stored twice). New: 56 MB app, map stored once.
  The map file moved from `app/src/main/assets/at.pmtiles` to `data/map/at.pmtiles`.
- Bugs and ideas: a form under Settings sends a report through a small relay (`relay/`, Cloudflare Worker) onto the
  public GitHub issue list. The trail mile goes along only when switched on.
- Weather: the "Next 12 Hours / Next 24 Hours" switch is gone; the page always shows the next 24 hours.
- Licence: GNU GPL 3. Version 1.1 to 1.2, versionCode 2 to 3.
- Tested on the hidden emulator (Android 15) with a local stand-in server: clean download; download cut at 40 MB then
  continued; a damaged full-size file caught and removed; mobile-data warning; report sent through the real relay script
  with and without the trail mile; 24-hour block. No crashes. Not yet on a real phone.
- Undo: `git revert` the 1.2 commit and move `data/map/at.pmtiles` back into `app/src/main/assets/`.
