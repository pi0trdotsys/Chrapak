# The interactive mockup

🇬🇧 English · [🇵🇱 Polski](mockup.pl.md)

Part of [Chrapak](../README.md).

This is a web version of the app's screens, made before the Android app. It shows 30 nights of invented data, does not record anything and does not connect to any server. The interface is in Polish.

## Screens

| ![Night: the button that starts listening, the start time and a checklist](mockup/noc.png) | ![Report: the score, the statistics and the beginning of the timeline](mockup/raport.png) | ![Events: clips with a waveform and a player](mockup/zdarzenia.png) |
|:---:|:---:|:---:|
| Night | Report | Events |

| ![Trends: the snoring time and average SpO₂ of the last seven nights](mockup/trendy.png) | ![Settings: five themes to choose from](mockup/ustawienia.png) |
|:---:|:---:|
| Trends | Settings |

![The report on a wide screen: a score of 36, statistics, and a timeline of the whole night with sleep stages, snoring, SpO₂ and heart rate](mockup/raport-szeroki.png)

*The report on a wide screen: the score, the statistics and a timeline of the whole night.*

- **Noc** (night): start and stop listening, the schedule, a checklist before sleep.
- **Raport** (report): the score, the statistics of the night, observations, and one timeline with sleep stages, snoring, SpO₂ and heart rate.
- **Zdarzenia** (events): clips with a player, filters, and marking of false ones.
- **Trendy** (trends): 7, 30 and 90 nights, and how alcohol, a late meal or sleeping on your back change the snoring.
- **Ustawienia** (settings): the theme, data sources, sensitivity, storage, battery settings on Xiaomi with HyperOS, and privacy.

## Themes

You choose a theme in **Ustawienia → Wygląd** (settings, appearance), and the browser remembers it. Only the colours and the rounding of the corners change; the layout is the same everywhere.

| ![Drawing of the report in the Midnight theme](themes/polnoc.svg) | ![Drawing of the report in the Ember theme](themes/zar.svg) | ![Drawing of the report in the Forest theme](themes/las.svg) | ![Drawing of the report in the OLED Black theme](themes/oled.svg) | ![Drawing of the report in the Day theme](themes/dzien.svg) |
|:---:|:---:|:---:|:---:|:---:|
| **Midnight** (Północ) | **Ember** (Żar) | **Forest** (Las) | **OLED Black** (Czerń OLED) | **Day** (Dzień) |
| Navy and violet. The default. | Warm brown and pink, little blue light. For the bedroom. | Deep green and sage. | Pure black. Saves battery on an OLED screen. | Light, like paper. For the morning report. |

*These are drawings, not screenshots.* A script makes them from the colours in [`src/styles.css`](../src/styles.css), so they match the real palette. After changing the colours, refresh them:

```bash
node scripts/generate-theme-svgs.mjs
```

The themes of the Android app are in the [main README](../README.md#screenshots).

## Run it

You need [Bun](https://bun.sh), or Node.js 22.12 or newer.

```bash
bun install
bun run dev      # prints the address to open
bun run test
bun run build
```

## The data

All the nights are generated in [`src/data/mock.ts`](../src/data/mock.ts). The types in that file (`SnoreEvent`, `SleepStage`, `VitalSample` and `Night`) were the pattern for the data model of the Android app.

The mockup was built in [Lovable](https://lovable.dev). Changes pushed to the connected branch also appear in its editor, so do not rewrite history that is already published.
