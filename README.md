<p align="center"><img src="docs/icon/icon.svg" alt="Chrapak icon" width="120"></p>

# Chrapak

**Snore recording and sleep analysis app for Android · Aplikacja na Androida do nagrywania i analizy chrapania podczas snu**

🇬🇧 English · [🇵🇱 Polski](README.pl.md)

[![License](https://img.shields.io/github/license/pi0trdotsys/Chrapak)](LICENSE)
[![Latest release](https://img.shields.io/github/v/release/pi0trdotsys/Chrapak)](https://github.com/pi0trdotsys/Chrapak/releases/latest)
![Android](https://img.shields.io/badge/Android-Kotlin-3DDC84?logo=android&logoColor=white)
[![OpenSSF Scorecard](https://img.shields.io/ossf-scorecard/github.com/pi0trdotsys/Chrapak)](https://scorecard.dev/viewer/?uri=github.com/pi0trdotsys/Chrapak)

An app that **records and analyses your snoring during sleep** and sets it against data from a ring and a band: sleep stages, blood oxygen saturation (SpO₂) and heart rate. Recordings stay on the phone.

The project has two parts:

| Part | Where | Status |
|---|---|---|
| **Interactive mockup** (React, test data) | `src/` | done, with five visual themes |
| **Android app** (Kotlin, Jetpack Compose) | `android/` | runs on a phone: automatic listening (the night, and naps at any time outside the night, confirmed by sound), two-stage detection, a Health Connect report, recording analysis, a widget, a live activity, Material You themes. Waiting for a full-night test |

Target hardware: an Android phone (microphone), with **RingConn Gen 2 Air** and **Xiaomi Smart Band 10** as sleep data sources through Health Connect.

## Android app: screenshots

Screenshots from a phone (Poco running Android 17, Dark theme). The report and recordings show test data: imitated snoring from a few minutes of trials, not a real night.

<table>
  <tr>
    <td align="center"><img src="docs/screens/noc-nasluch.png" width="230" alt="Night screen while listening"><br><sub>Night: listening in progress</sub></td>
    <td align="center"><img src="docs/screens/noc-gotowosc.png" width="230" alt="Night screen, standby and checklist"><br><sub>Night: standby and checklist</sub></td>
    <td align="center"><img src="docs/screens/raport.png" width="230" alt="Morning report"><br><sub>Report</sub></td>
  </tr>
  <tr>
    <td align="center"><img src="docs/screens/raport-os-czasu.png" width="230" alt="Night timeline"><br><sub>Timeline and conclusions</sub></td>
    <td align="center"><img src="docs/screens/nagrania.png" width="230" alt="List of snore recordings"><br><sub>Recordings</sub></td>
    <td align="center"><img src="docs/screens/analiza.png" width="230" alt="Recording analysis"><br><sub>Analysis: rhythm, pauses, bands</sub></td>
  </tr>
  <tr>
    <td align="center"><img src="docs/screens/analiza-model.png" width="230" alt="What the YAMNet model hears"><br><sub>Analysis: what YAMNet hears</sub></td>
    <td align="center"><img src="docs/screens/ustawienia.png" width="230" alt="Automatic listening settings"><br><sub>Settings: automation</sub></td>
    <td align="center"><img src="docs/screens/ustawienia-wyglad.png" width="230" alt="Theme picker"><br><sub>Settings: appearance</sub></td>
  </tr>
</table>

### Widget and live activity

The 1×1 / 2×1 home-screen widget shows the current state: Listening, Standby, Checking (a nap candidate is waiting for confirmation) or Off. On Android 16+ an ongoing listening session is also a promoted notification, a chip with a timer in the status bar. The chip appears only once a nap has been confirmed by sound in the room, so a false alarm never shows it.

<img src="docs/screens/widget-stany.png" width="460" alt="The widget in four states: Off, Standby, Checking, Listening">

<img src="docs/screens/live-update-chip.png" width="360" alt="Live activity chip in the status bar">

> The widget and chip screenshots come from an Android emulator (I did not take them on the phone because the lock screen and status bar show personal data). The look on a Poco may differ slightly.

### App themes

The same screen in six themes (the seventh, System, picks Light or Dark according to the phone). Material You takes its colours from the phone's wallpaper.

<img src="docs/screens/motywy-noc.png" alt="Night screen in the themes: Dark, Light, Material You, Ember, Forest, OLED Black">

<img src="docs/screens/motywy-raport.png" alt="Report in the themes: Dark, Light, Material You, Ember, Forest, OLED Black">

## Features

- Records snoring through the night in a foreground service and saves only short clips with events; audio is analysed on the device and never sent anywhere.
- Two-stage detection: a cheap always-on energy gate, then the YAMNet classifier ("Snoring" class) only when the gate trips.
- Automatic listening: standby with a night window, plus nap detection at any time outside the night, confirmed by sound; a Quick Settings tile starts a nap session manually.
- Morning report with a combined timeline (sleep stages, snoring, SpO₂, heart rate) and conclusions, using sleep data read from Health Connect.
- Recordings list with playback, filters and false-hit marking, and an on-device clip analysis (rhythm, pauses, frequency bands, what YAMNet hears).
- 1×1 / 2×1 widget and, on Android 16+, a promoted live-activity notification.
- Themes: System, Light, Dark, Material You, Ember (Żar), Forest (Las) and OLED Black.
- Interactive web mockup of the app with 30 nights of test data.

## Tech stack

- **Android app (`android/`):** Kotlin, Jetpack Compose, Room, foreground service of type `microphone`, Health Connect, LiteRT (YAMNet). minSdk 26, compile/target SDK 37.
- **Mockup (`src/`):** React 19, TanStack Start, Tailwind CSS 4, Recharts, Vite; Bun.
- **Release:** GitHub Actions workflow that builds the signed APK on every `v*` tag.

## Getting started

Install the Android app from the [latest release](https://github.com/pi0trdotsys/Chrapak/releases/latest) (`chrapak-<version>.apk`).

Build it yourself (JDK 17+ and the Android SDK, platform 37; create `android/local.properties` with `sdk.dir=<path to the SDK>`). The YAMNet model is not in the repository and the build fails without it:

```sh
cd android
./scripts/fetch-yamnet.sh          # downloads app/src/main/assets/yamnet.tflite (checks SHA-256)
./gradlew :app:testDebugUnitTest
./gradlew :app:assembleDebug       # app/build/outputs/apk/debug/app-debug.apk
```

Signing, the release build and all other details are in [`android/README.md`](android/README.md). To run the mockup, see [Running the mockup](#running-the-mockup) below.

## Verify the release

Releases built after 1.10.0 carry a build provenance attestation for the APK (who built it, from which commit and workflow). With [GitHub CLI](https://cli.github.com/) 2.49.0 or newer, download the APK and run:

```sh
gh attestation verify chrapak-X.Y.Z.apk --repo pi0trdotsys/Chrapak
```

Success means the file is byte for byte what this repository's release workflow built. The CycloneDX SBOM next to it (`chrapak-X.Y.Z.sbom.cdx.json`) is attached as a plain file and is not attested. Details: [`android/README.md`](android/README.md).

## Contributing

Versions, the changelog and release tags are generated by [release-please](https://github.com/googleapis/release-please)
from [Conventional Commits](https://www.conventionalcommits.org/). Title commits and pull requests like
`feat: ...` (minor release), `fix: ...` (patch), `feat!: ...` (major) or `docs:`, `ci:`, `chore:`, `test:`
(no release). Squash merges use the pull request title, and the `PR title` check enforces the format.

## Project status

Active.

## License

MIT - see [LICENSE](LICENSE).

## Mockup themes

> The previews below come from the web mockup. The Android app's themes are in the section above.

You pick a theme in **Settings → Appearance** and the choice is remembered in the browser. Themes change only colours and corner radii; the screen layout is the same everywhere.

<table>
  <tr>
    <th align="center">Midnight</th>
    <th align="center">Ember</th>
    <th align="center">Forest</th>
    <th align="center">OLED Black</th>
    <th align="center">Day</th>
  </tr>
  <tr>
    <td><img src="docs/themes/polnoc.svg" alt="Midnight theme" width="190"></td>
    <td><img src="docs/themes/zar.svg" alt="Ember theme" width="190"></td>
    <td><img src="docs/themes/las.svg" alt="Forest theme" width="190"></td>
    <td><img src="docs/themes/oled.svg" alt="OLED Black theme" width="190"></td>
    <td><img src="docs/themes/dzien.svg" alt="Day theme" width="190"></td>
  </tr>
  <tr>
    <td valign="top">Navy and violet. The default.</td>
    <td valign="top">Warm brown and pink, little blue light. For the bedroom.</td>
    <td valign="top">Deep green and sage.</td>
    <td valign="top">Pure black. Saves battery on an OLED screen.</td>
    <td valign="top">Light, paper-like. For the morning report.</td>
  </tr>
</table>

The previews are generated from the tokens in [`src/styles.css`](src/styles.css), so they always match the real palette. After changing colours, refresh them with:

```sh
node scripts/generate-theme-svgs.mjs
```

## Mockup screens

- **Night**: start and stop listening, schedule, a pre-sleep checklist.
- **Report**: the snoring score, night statistics and a shared timeline (sleep stages, snoring, SpO₂, heart rate) with conclusions.
- **Events**: snore clips with a player, filters and marking of false hits.
- **Trends**: 7, 30 and 90 nights and the influence of factors (alcohol, a late meal, sleeping position).
- **Settings**: theme, data sources, detection sensitivity, storage, power (Xiaomi/HyperOS) and privacy.

The mockup uses 30 nights of test data from [`src/data/mock.ts`](src/data/mock.ts). The types in that file (`SnoreEvent`, `SleepStage`, `VitalSample`, `Night`) are the template for the Android app's data model.

## Running the mockup

You need [Bun](https://bun.sh) (or Node.js 20+).

```sh
bun install
bun run dev      # dev server
bun run test     # tests
bun run build    # production build
```

## How detection is meant to work

The priority is minimal power use, because the phone records all night:

1. **A cheap gate** runs all the time: energy in the 100–2000 Hz band on short frames (16 kHz, mono) with an adaptive threshold relative to the room's silence level. It uses no model.
2. **A classifier** (YAMNet, the "Snoring" class) wakes up only when the gate crosses the threshold.
3. A circular buffer in memory holds a few seconds of audio from before the event. Only clips with events are written to disk, never the whole night.

Details and the state of the work: [`android/`](android/).

## Privacy

Audio is analysed on the device and is not sent anywhere. Sleep, saturation and heart rate data are read from Health Connect with the user's consent. The app uses the internet for one thing only: to check for a new version on GitHub and download it.

## Built with

The mockup was built in [Lovable](https://lovable.dev). Changes pushed to the connected branch sync with the Lovable editor, so do not rewrite published git history.
