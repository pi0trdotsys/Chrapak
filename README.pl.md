<p align="center"><img src="docs/icon/icon.svg" alt="Ikona Chrapak" width="120"></p>

# Chrapak

**Snore recording and sleep analysis app for Android · Aplikacja na Androida do nagrywania i analizy chrapania podczas snu**

[🇬🇧 English](README.md) · 🇵🇱 Polski

[![License](https://img.shields.io/github/license/pi0trdotsys/Chrapak)](LICENSE)
[![Najnowsze wydanie](https://img.shields.io/github/v/release/pi0trdotsys/Chrapak)](https://github.com/pi0trdotsys/Chrapak/releases/latest)
![Android](https://img.shields.io/badge/Android-Kotlin-3DDC84?logo=android&logoColor=white)

Aplikacja, która **nagrywa i analizuje Twoje chrapanie podczas snu** oraz zestawia je z danymi z pierścienia i opaski: fazami snu, saturacją (SpO₂) i tętnem. Nagrania zostają na telefonie.

Projekt ma dwie części:

| Część | Gdzie | Stan |
|---|---|---|
| **Makieta interaktywna** (React, dane testowe) | `src/` | gotowa, z pięcioma motywami wyglądu |
| **Aplikacja na Androida** (Kotlin, Jetpack Compose) | `android/` | działa na telefonie: automatyczny nasłuch (noc i drzemki o każdej porze poza nocą, potwierdzane dźwiękiem), detekcja dwustopniowa, raport z Health Connect, analiza nagrań, widżet, aktywność na żywo, motywy z Material You. Czeka na test pełnej nocy |

Docelowy sprzęt: telefon z Androidem (mikrofon), **RingConn Gen 2 Air** i **Xiaomi Smart Band 10** jako źródła danych o śnie przez Health Connect.

## Aplikacja na Androida: zrzuty ekranu

Zrzuty z telefonu (Poco z Androidem 17, motyw Ciemny). Raport i nagrania pokazują dane testowe: naśladowane chrapanie z kilkuminutowych prób, a nie prawdziwą noc.

<table>
  <tr>
    <td align="center"><img src="docs/screens/noc-nasluch.png" width="230" alt="Ekran Noc podczas nasłuchu"><br><sub>Noc: nasłuch trwa</sub></td>
    <td align="center"><img src="docs/screens/noc-gotowosc.png" width="230" alt="Ekran Noc, czuwanie i lista kontrolna"><br><sub>Noc: czuwanie i lista kontrolna</sub></td>
    <td align="center"><img src="docs/screens/raport.png" width="230" alt="Poranny raport"><br><sub>Raport</sub></td>
  </tr>
  <tr>
    <td align="center"><img src="docs/screens/raport-os-czasu.png" width="230" alt="Oś czasu nocy"><br><sub>Oś czasu i wnioski</sub></td>
    <td align="center"><img src="docs/screens/nagrania.png" width="230" alt="Lista nagrań chrapania"><br><sub>Nagrania</sub></td>
    <td align="center"><img src="docs/screens/analiza.png" width="230" alt="Analiza nagrania"><br><sub>Analiza: rytm, przerwy, pasma</sub></td>
  </tr>
  <tr>
    <td align="center"><img src="docs/screens/analiza-model.png" width="230" alt="Co słyszy model YAMNet"><br><sub>Analiza: co słyszy YAMNet</sub></td>
    <td align="center"><img src="docs/screens/ustawienia.png" width="230" alt="Ustawienia automatycznego nasłuchu"><br><sub>Ustawienia: automat</sub></td>
    <td align="center"><img src="docs/screens/ustawienia-wyglad.png" width="230" alt="Wybór motywu"><br><sub>Ustawienia: wygląd</sub></td>
  </tr>
</table>

### Widżet i aktywność na żywo

Widżet 1×1 / 2×1 na ekran główny pokazuje bieżący stan: Nasłuch, Czuwam, Sprawdzam (kandydat na drzemkę czeka na potwierdzenie) albo Wyłączony. Na Androidzie 16+ trwający nasłuch jest też promowanym powiadomieniem, czyli chipem z czasem w pasku stanu. Chip pojawia się dopiero wtedy, gdy drzemka jest potwierdzona dźwiękiem w pokoju, więc fałszywy alarm go nie pokazuje.

<img src="docs/screens/widget-stany.png" width="460" alt="Widżet w czterech stanach: Wyłączony, Czuwam, Sprawdzam, Nasłuch">

<img src="docs/screens/live-update-chip.png" width="360" alt="Chip aktywności na żywo w pasku stanu">

> Zrzuty widżetu i chipa pochodzą z emulatora Androida (z telefonu nie robiłem ich, bo ekran blokady i pasek stanu pokazują dane osobiste). Wygląd na Poco może się nieco różnić.

### Motywy w aplikacji

Ten sam ekran w sześciu motywach (siódmy, Systemowy, wybiera Jasny lub Ciemny według telefonu). Material You bierze kolory z tapety telefonu.

<img src="docs/screens/motywy-noc.png" alt="Ekran Noc w motywach: Ciemny, Jasny, Material You, Żar, Las, Czerń OLED">

<img src="docs/screens/motywy-raport.png" alt="Raport w motywach: Ciemny, Jasny, Material You, Żar, Las, Czerń OLED">

## Funkcje

- Nagrywa chrapanie przez całą noc w usłudze pierwszoplanowej i zapisuje tylko krótkie klipy ze zdarzeniami; dźwięk jest analizowany na urządzeniu i nigdzie nie wysyłany.
- Detekcja dwustopniowa: tania, stale działająca bramka energii, a potem klasyfikator YAMNet (klasa „Snoring”) tylko wtedy, gdy bramka przekroczy próg.
- Automatyczny nasłuch: czuwanie z oknem nocnym oraz wykrywanie drzemek o dowolnej porze poza nocą, potwierdzane dźwiękiem; kafelek w Szybkich ustawieniach włącza nasłuch drzemki ręcznie.
- Poranny raport ze wspólną osią czasu (fazy snu, chrapanie, SpO₂, tętno) i wnioskami, na danych o śnie odczytanych z Health Connect.
- Lista nagrań z odtwarzaniem, filtrami i oznaczaniem fałszywych trafień oraz analiza klipu na telefonie (rytm, przerwy, pasma, co słyszy YAMNet).
- Widżet 1×1 / 2×1 i, na Androidzie 16+, promowane powiadomienie z aktywnością na żywo.
- Motywy: Systemowy, Jasny, Ciemny, Material You, Żar, Las i Czerń OLED.
- Interaktywna makieta webowa aplikacji z 30 nocami danych testowych.

## Technologie

- **Aplikacja Android (`android/`):** Kotlin, Jetpack Compose, Room, usługa pierwszoplanowa typu `microphone`, Health Connect, LiteRT (YAMNet). minSdk 26, compile/target SDK 37.
- **Makieta (`src/`):** React 19, TanStack Start, Tailwind CSS 4, Recharts, Vite; Bun.
- **Wydania:** workflow GitHub Actions, który buduje podpisane APK na każdy tag `v*`.

## Jak zacząć

Zainstaluj aplikację na Androida z [najnowszego wydania](https://github.com/pi0trdotsys/Chrapak/releases/latest) (`chrapak-<wersja>.apk`).

Budowanie samodzielnie (JDK 17+ i Android SDK, platforma 37; utwórz `android/local.properties` z linią `sdk.dir=<ścieżka do SDK>`). Modelu YAMNet nie ma w repozytorium, a build bez niego się nie uda:

```sh
cd android
./scripts/fetch-yamnet.sh          # pobiera app/src/main/assets/yamnet.tflite (sprawdza SHA-256)
./gradlew :app:testDebugUnitTest
./gradlew :app:assembleDebug       # app/build/outputs/apk/debug/app-debug.apk
```

Podpis, build release i pozostałe szczegóły są w [`android/README.md`](android/README.md). Uruchomienie makiety: patrz [Uruchomienie makiety](#uruchomienie-makiety) niżej.

## Zweryfikuj wydanie

Wydania zbudowane po 1.10.0 mają poświadczenie pochodzenia buildu dla APK (kto, z którego commita i workflow je zbudował). Mając [GitHub CLI](https://cli.github.com/) w wersji 2.49.0 lub nowszej, pobierz APK i uruchom:

```sh
gh attestation verify chrapak-X.Y.Z.apk --repo pi0trdotsys/Chrapak
```

Sukces oznacza, że plik jest bajt w bajt tym, co zbudował workflow wydań tego repozytorium. SBOM w formacie CycloneDX obok (`chrapak-X.Y.Z.sbom.cdx.json`) jest zwykłym załącznikiem i nie ma poświadczenia. Szczegóły: [`android/README.md`](android/README.md).

## Współtworzenie

Wersje, changelog i tagi wydań generuje [release-please](https://github.com/googleapis/release-please)
z commitów w konwencji [Conventional Commits](https://www.conventionalcommits.org/). Tytuły commitów i PR
piszemy jako `feat: ...` (wydanie minor), `fix: ...` (patch), `feat!: ...` (major) albo `docs:`, `ci:`,
`chore:`, `test:` (bez wydania). Squash-merge używa tytułu PR, a format pilnuje check `PR title`.

## Status projektu

Aktywny.

## Licencja

MIT - zobacz [LICENSE](LICENSE).

## Motywy wyglądu (makieta)

> Podglądy poniżej pochodzą z makiety webowej. W aplikacji na Androida motywy są w sekcji wyżej.


Motyw wybierasz w **Ustawienia → Wygląd**, a wybór zapamiętuje się w przeglądarce. Motywy zmieniają tylko kolory i zaokrąglenia, układ ekranów jest wszędzie ten sam.

<table>
  <tr>
    <th align="center">Północ</th>
    <th align="center">Żar</th>
    <th align="center">Las</th>
    <th align="center">Czerń OLED</th>
    <th align="center">Dzień</th>
  </tr>
  <tr>
    <td><img src="docs/themes/polnoc.svg" alt="Motyw Północ" width="190"></td>
    <td><img src="docs/themes/zar.svg" alt="Motyw Żar" width="190"></td>
    <td><img src="docs/themes/las.svg" alt="Motyw Las" width="190"></td>
    <td><img src="docs/themes/oled.svg" alt="Motyw Czerń OLED" width="190"></td>
    <td><img src="docs/themes/dzien.svg" alt="Motyw Dzień" width="190"></td>
  </tr>
  <tr>
    <td valign="top">Granat i fiolet. Domyślny.</td>
    <td valign="top">Ciepły brąz i róż, mało niebieskiego światła. Do sypialni.</td>
    <td valign="top">Głęboka zieleń i szałwia.</td>
    <td valign="top">Czysta czerń. Oszczędza baterię na ekranie OLED.</td>
    <td valign="top">Jasny, papierowy. Do porannego raportu.</td>
  </tr>
</table>

Podglądy powstają z tokenów w [`src/styles.css`](src/styles.css), więc zawsze odpowiadają prawdziwej palecie. Po zmianie kolorów odśwież je poleceniem:

```sh
node scripts/generate-theme-svgs.mjs
```

## Ekrany makiety

- **Noc**: start i stop nasłuchu, harmonogram, lista kontrolna przed snem.
- **Raport**: wynik chrapania, statystyki nocy i wspólna oś czasu (fazy snu, chrapanie, SpO₂, tętno) oraz wnioski.
- **Zdarzenia**: klipy z chrapaniem z odtwarzaczem, filtrami i oznaczaniem fałszywych trafień.
- **Trendy**: 7, 30 i 90 nocy oraz wpływ czynników (alkohol, późny posiłek, pozycja snu).
- **Ustawienia**: motyw, źródła danych, czułość wykrywania, pamięć, zasilanie (Xiaomi/HyperOS) i prywatność.

Makieta używa 30 nocy danych testowych z [`src/data/mock.ts`](src/data/mock.ts). Typy w tym pliku (`SnoreEvent`, `SleepStage`, `VitalSample`, `Night`) są wzorem dla modelu danych aplikacji na Androida.

## Uruchomienie makiety

Potrzebujesz [Bun](https://bun.sh) (albo Node.js 20+).

```sh
bun install
bun run dev      # serwer deweloperski
bun run test     # testy
bun run build    # build produkcyjny
```

## Jak ma działać detekcja

Priorytetem jest minimalne zużycie energii, bo telefon nagrywa całą noc:

1. **Tania bramka** działa cały czas: energia w paśmie 100–2000 Hz na krótkich ramkach (16 kHz, mono) z adaptacyjnym progiem względem poziomu ciszy w pokoju. Nie używa żadnego modelu.
2. **Klasyfikator** (YAMNet, klasa „Snoring") budzi się tylko wtedy, gdy bramka przekroczy próg.
3. Bufor kołowy w pamięci przechowuje kilka sekund dźwięku przed zdarzeniem. Na dysk trafiają wyłącznie klipy ze zdarzeniami, a nie cała noc.

Szczegóły i stan prac: [`android/`](android/).

## Prywatność

Dźwięk jest analizowany na urządzeniu i nie jest nigdzie wysyłany. Dane o śnie, saturacji i tętnie są odczytywane z Health Connect za zgodą użytkownika. Aplikacja łączy się z internetem tylko po to, żeby sprawdzić i pobrać nową wersję z GitHuba.

## Zbudowano w

Makieta została zbudowana w [Lovable](https://lovable.dev). Zmiany wypchnięte na połączoną gałąź synchronizują się z edytorem Lovable, dlatego nie przepisuj opublikowanej historii gita.
