<div align="center">

<img src="docs/icon/icon.svg" width="96" alt="">

# Chrapak

**Records your snoring at night and shows in the morning how much there was, when, and how it sounded.**

🇬🇧 English · [🇵🇱 Polski](README.pl.md)

[![Web CI](https://github.com/pi0trdotsys/Chrapak/actions/workflows/web-ci.yml/badge.svg)](https://github.com/pi0trdotsys/Chrapak/actions/workflows/web-ci.yml)
[![Release](https://img.shields.io/github/v/release/pi0trdotsys/Chrapak)](https://github.com/pi0trdotsys/Chrapak/releases/latest)
![Android 8+](https://img.shields.io/badge/Android-8%2B-3DDC84?logo=android&logoColor=white)
[![License](https://img.shields.io/github/license/pi0trdotsys/Chrapak)](LICENSE)
[![OpenSSF Scorecard](https://img.shields.io/ossf-scorecard/github.com/pi0trdotsys/Chrapak)](https://scorecard.dev/viewer/?uri=github.com/pi0trdotsys/Chrapak)

[**Download**](https://github.com/pi0trdotsys/Chrapak/releases/latest) · [Changelog (in Polish)](https://github.com/pi0trdotsys/Chrapak/releases) · [Report a problem](https://github.com/pi0trdotsys/Chrapak/issues)

</div>

Put your phone by the bed and go to sleep. Chrapak, an app for Android, listens through the night, saves short clips of the snoring, and has a report ready in the morning. The sound is analysed on the phone and is not sent anywhere.

If your ring or band writes to Health Connect, the report shows the snoring next to your sleep stages, blood oxygen (SpO₂) and heart rate. The app speaks English and Polish, like your phone or as you pick in the settings. This repository also holds its [interactive mockup](docs/mockup.md), which runs in a browser.

## Screenshots

| ![The Noc (Night) screen while listening: a round stop button, the time and the sound level in the room](docs/screens/noc-nasluch.png) | ![The Raport (Report) screen: a score, the snoring time, the share of the night, the number of episodes](docs/screens/raport.png) | ![Analysis of one recording: the waveform with 12 snores marked, the rhythm and the longest pause](docs/screens/analiza.png) |
|:---:|:---:|:---:|
| **Listening.** The round button stops it. Below: the time since the start, the number of episodes and the sound level in the room | **Morning report.** The score out of 100, the snoring time, its share of the night, the number of episodes and the loudest sound | **One recording.** The waveform with 12 snores marked, then their number, the rhythm, the longest pause and the loudest snore |

<details>
<summary>More screens</summary>

| ![Night screen in standby: listening will start by itself at 23:00](docs/screens/noc-spoczynek.png) | ![Checklist before the night: microphone, notifications, battery exemption, charger](docs/screens/noc-gotowosc.png) | ![Timeline of the recording and the longest episode](docs/screens/raport-os-czasu.png) |
|:---:|:---:|:---:|
| **Standby.** The round button starts listening now. The card below says that it will start by itself, from 23:00 to 07:00 | **Checklist.** Ready for the night: microphone, notifications, battery saving exemption, phone on the charger | **Timeline.** When the sounds came; there is no sleep data for this test. Below: the longest episode, 1 min 20 s of snoring without a break |
| ![List of recordings with buttons to play, analyse, keep or delete](docs/screens/nagrania.png) | ![What the YAMNet model heard: the chance of snoring second by second and the most common sounds](docs/screens/analiza-model.png) | ![Settings of automatic listening: the hours and nap detection](docs/screens/ustawienia.png) |
| **Recordings.** Each with its length, loudest point and certainty, and buttons to play, analyse, keep, mark as false or delete | **What the model heard.** The chance of snoring second by second, and the most common sounds with their shares | **Automatic listening.** Switches for the whole feature, fixed hours, naps in the daytime and a summary after the night |
| ![List of seven themes in the settings](docs/screens/ustawienia-wyglad.png) | ![The widget in four states: off, standby, checking for a nap, listening](docs/screens/widget-stany.png) | ![A chip with a moon icon and a timer in the status bar](docs/screens/live-update-chip.png) |
| **Themes.** From the top: System, Light, Dark, Material You, Ember, Forest and OLED Black | **Widget.** Top row: off, waiting until 12:00. Bottom row: checking for a nap, listening | **Live status.** A moon and a timer in the status bar, on Android 16 or newer |

![The Night screen in six themes: Dark, Light, Material You, Ember, Forest, OLED Black](docs/screens/motywy-noc.png)

![The report in the same six themes](docs/screens/motywy-raport.png)

The Night screen and the report, from the left: Dark, Light, Material You, Ember, Forest and OLED Black. The seventh theme, System, picks Light or Dark to match the phone. Material You takes its colours from the wallpaper and needs Android 12 or newer.

</details>

*The app is in Polish, so the captions say what is on each screen. Taken on a phone in November 2026, during a test of a few minutes with imitated snoring, so this is not a real night. The app has changed since: a recording this short no longer gets a score. The widget and the status bar chip come from an emulator, so they can look a little different on your phone.*

## Features

- **Only short clips are saved.** In the morning you listen to the snoring, not to eight hours of silence.
- **It starts and stops by itself.** Set your hours once and the phone listens in that window every night, also with the screen off.
- **It notices naps.** When the phone lies still outside those hours, Chrapak checks by the sound whether you are asleep. You can also start a nap from Quick Settings.
- **Loud breathing is not snoring.** It has its own time in the report and does not raise the score. When you correct a few recordings, the line between the two adapts to you.
- **A report for every night.** A score from 0 to 100, the snoring time, the number of episodes, and a timeline with sleep stages, SpO₂ and heart rate.
- **Recordings you can check.** Play them, keep them, mark false ones, share or delete them. The analysis shows the rhythm, the pauses and what the model heard second by second.
- **Your own use of the phone does not count.** While you use it, play a video or talk, nothing is saved as snoring. Five minutes after you put it down the listening returns, even if white noise keeps playing.
- **An empty report explains itself.** You can see how long the phone listened, what it rejected and why. A diagnostic mode keeps the rejected sounds of one night, so you can listen to them.
- **Notifications you can turn off one by one.** A silent summary after the night, a weekly summary on Sunday, and a reminder about the charger half an hour before the start.
- **A widget, a live status and seven themes.** Among them are Material You and pure black for OLED screens.

## Getting started

### Install

1. On a phone with Android 8 or newer, download the APK from the [latest release](https://github.com/pi0trdotsys/Chrapak/releases/latest) and open it. The first time, Android asks you to allow installing it.
2. Open Chrapak, tap **Start listening**, and allow the microphone and the notifications.
3. To have it start by itself, go to **Settings**, turn on **Automatic listening** and set your hours.
4. In the same place, under **Battery saving**, tap **Allow background work**. On a Xiaomi or POCO phone also turn on Autostart and set the battery to no restrictions. Without this the phone can delay or skip the start.
5. Plug the phone in and put it by the bed. **Room calibration** in the settings helps in a very quiet bedroom.

### Update

Download the newer APK from the [releases](https://github.com/pi0trdotsys/Chrapak/releases/latest) and open it. Your recordings and settings stay. Only versions older than 1.9.0 have to be uninstalled first, which deletes the recordings: they were signed with different keys. From the first version after 1.10.0 the app also shows new versions by itself and installs them when you agree. About once a day it checks in the background too, and sends one notification per version, with the list of changes and an **Update** button; a switch in the **Updates** section turns it off. Nothing is shown or installed while a night is being recorded.

### Check where the file comes from

Releases after 1.10.0 carry an attestation: a signed record of the commit and the workflow that built the APK. With [GitHub CLI](https://cli.github.com/) 2.49.0 or newer you can check a downloaded file:

```bash
gh attestation verify chrapak-X.Y.Z.apk --repo pi0trdotsys/Chrapak
```

If it succeeds, the file is exactly what this repository's workflow built. The list of dependencies next to it (`chrapak-X.Y.Z.sbom.cdx.json`) is a plain attachment without an attestation.

### Build from source

You need JDK 17 or newer and the Android SDK (platform 37). Put the path to the SDK in `android/local.properties` as `sdk.dir=<path>`. The YAMNet model is not in the repository and the build stops without it, so the script downloads it and checks its SHA-256.

```bash
git clone https://github.com/pi0trdotsys/Chrapak.git
cd Chrapak/android
./scripts/fetch-yamnet.sh
./gradlew :app:assembleDebug
```

The APK is written to `android/app/build/outputs/apk/debug/app-debug.apk`. Signing and the release build are described in [`android/README.md`](android/README.md) (in Polish).

## How detection works

The phone works all night, so the first step is as cheap as possible:

1. **A simple gate listens all the time.** It compares the energy between 100 and 2,000 Hz with how quiet your room is. No model runs yet.
2. **The model wakes up when the gate opens.** About once a second YAMNet, a sound recognition model, says whether it hears snoring, breathing, speech, television or something else.
3. **Each episode is judged at its end.** It is snoring when snoring beat breathing in at least 60% of the seconds in which either was clear; your corrections move this line. The other clear episodes are loud breathing. Speech, television, rustling and coughing are dropped without saving the sound.
4. **Only clips reach the storage.** The last 5 seconds are always kept in memory, so a clip begins just before the sound. Clips of loud breathing and of sounds the model was not sure about are limited to 10 of each a night. They disappear after a week, unless you keep them.

The score is the share of the night with snoring: 30% or more gives 100. Recordings shorter than 30 minutes get no score. Every stage, with the measurements behind it, is described in [`android/README.md`](android/README.md) (in Polish).

## Automatic listening

- **At night.** In standby the microphone is off. Chrapak turns it on at the start of your hours, 23:00–07:00 unless you change them, and off at the end.
- **During naps.** Outside those hours, when the screen has been off for 15 minutes and the phone lies still, the app listens for up to 20 minutes. Speech, television or footsteps call the nap off; snoring or calm breathing confirm it. It ends when you turn on the screen or after 3 hours.
- **By hand.** On Android 10 or newer, add the **Chrapak** tile to Quick Settings. One tap listens for 3 hours or until the next tap.
- **On the home screen.** The widget says whether Chrapak listens, waits, checks for a nap or is off. On Android 16 or newer a chip with a timer also appears in the status bar, but for a nap only once it is confirmed.
- **After a restart.** Open Chrapak once after restarting the phone or updating the app, because Android does not let it turn on the microphone from the background. A notification reminds you.

## Sleep data from a ring or a band

In the settings, under **Źródła danych** (data sources), tap **Połącz Health Connect**. Chrapak reads sleep stages, heart rate and SpO₂ from every app that writes them there, and shows what each app wrote and how late.

- **RingConn Gen 2 Air** writes all three, but hours later. The timeline fills in during the day, and the ring cannot tell the app that you have just fallen asleep.
- **Xiaomi Smart Band 10** was meant to be the second source, but in the tests it wrote nothing to Health Connect.

## Interactive mockup

The screens were first designed as a web page with 30 nights of invented data. It also has what the app does not have yet: trends and tags such as alcohol or a late meal.

![The report in the mockup: a score of 36, statistics, and a timeline of the whole night with sleep stages, snoring, SpO₂ and heart rate](docs/mockup/raport-szeroki.png)

*The report in the mockup, from the top: the score, the statistics, and a timeline with sleep stages, snoring, SpO₂ and heart rate. The data is invented; this is not the app and not a real night.*

The other screens, the themes and the instructions for running it are on [a separate page](docs/mockup.md).

## Privacy

- **No account, no ads and no analytics.** Versions up to 1.10.0 do not even ask Android for access to the internet. Newer ones use it for one thing only: to look for a new version on GitHub (when you open the app and about once a day in the background) and download it.
- **Recordings stay in the app's private storage.** Android's own backup does not include them, and uninstalling the app deletes them. A clip leaves the app only when you share it or save it as a file.
- **Health data is only read, never written,** and only with your consent. You can withdraw it in Health Connect.

## Tech stack

- **App:** Kotlin, Jetpack Compose, Room, LiteRT with the YAMNet model, Health Connect, a foreground service with the microphone. `minSdk` 26, `targetSdk` 37.
- **Mockup:** React 19, TanStack Start, Tailwind CSS 4, Recharts, Vite and Bun.
- **Releases:** GitHub Actions tests, builds and signs the APK for every version tag.

## Development

The app's tests run in CI when a release is built, the mockup's checks on every pull request:

```bash
# app, in android/, after downloading the model
./gradlew :app:testDebugUnitTest

# mockup, in the main folder
bun install --frozen-lockfile
bun run lint
bun run test
bun run build
```

| Path | What is inside |
|---|---|
| `android/` | The app. Its [README](android/README.md) (in Polish) covers detection, background work, power use and signing |
| `src/` | The mockup |
| `docs/` | Screenshots, the icon and the [page about the mockup](docs/mockup.md) |

### Contributing

Titles of commits and pull requests follow [Conventional Commits](https://www.conventionalcommits.org/), because [release-please](https://github.com/googleapis/release-please) makes versions, the changelog and tags from them. The rules are in [CONTRIBUTING.md](CONTRIBUTING.md). The repository is connected to [Lovable](https://lovable.dev), so do not rewrite history that is already published.

## Project status

Active. Known limits:

- **The newest parts wait for a release.** Telling snoring from loud breathing, the diagnostics and deleting a whole night come with the first version after 1.10.0.
- **Detection is still being tuned.** Its limits come from short tests and a few nights of one person, so listen to the clips before you draw conclusions.
- **It was tested on one phone,** a POCO with Android 17. Automatic nap detection has not been confirmed there from start to finish, and the widget was checked only on an emulator.
- **Battery use over a whole night has not been measured.** Keep the phone on the charger.
- **Snoring clips take space.** They are not compressed: an hour of snoring is about 115 MB and stays until you delete it.
- **Loudness is given in dBFS,** relative to the phone's microphone. These are not decibels measured in the room.

## License

[MIT](LICENSE). The [YAMNet](https://github.com/tensorflow/models/tree/master/research/audioset/yamnet) model comes from Google and has its own license, Apache 2.0. The mockup was built in [Lovable](https://lovable.dev).

Chrapak shows observations, not a diagnosis. If you see long pauses between snores or wake up short of breath, talk to a doctor.
