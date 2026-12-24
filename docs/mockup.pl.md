# Interaktywna makieta

[🇬🇧 English](mockup.md) · 🇵🇱 Polski

Część projektu [Chrapak](../README.pl.md).

To internetowa wersja ekranów aplikacji, która powstała przed aplikacją na Androida. Pokazuje 30 nocy zmyślonych danych, niczego nie nagrywa i nie łączy się z żadnym serwerem.

## Ekrany

| ![Noc: przycisk włączający nasłuch, godzina startu i lista kontrolna](mockup/noc.png) | ![Raport: wynik, statystyki i początek osi czasu](mockup/raport.png) | ![Zdarzenia: klipy z przebiegiem i odtwarzaczem](mockup/zdarzenia.png) |
|:---:|:---:|:---:|
| Noc | Raport | Zdarzenia |

| ![Trendy: czas chrapania i średnie SpO₂ z siedmiu ostatnich nocy](mockup/trendy.png) | ![Ustawienia: pięć motywów do wyboru](mockup/ustawienia.png) |
|:---:|:---:|
| Trendy | Ustawienia |

![Raport na szerokim ekranie: wynik 36, statystyki i oś czasu całej nocy z fazami snu, chrapaniem, SpO₂ i tętnem](mockup/raport-szeroki.png)

*Raport na szerokim ekranie: wynik, statystyki i oś czasu całej nocy.*

- **Noc:** start i stop nasłuchu, harmonogram, lista kontrolna przed snem.
- **Raport:** wynik, statystyki nocy, wnioski i wspólna oś czasu z fazami snu, chrapaniem, SpO₂ i tętnem.
- **Zdarzenia:** klipy z odtwarzaczem, filtry i oznaczanie fałszywych trafień.
- **Trendy:** 7, 30 i 90 nocy oraz to, jak chrapanie zmieniają alkohol, późny posiłek albo spanie na plecach.
- **Ustawienia:** motyw, źródła danych, czułość wykrywania, pamięć, zasilanie na Xiaomi z HyperOS i prywatność.

## Motywy

Motyw wybierasz w **Ustawienia → Wygląd**, a przeglądarka go zapamiętuje. Zmieniają się tylko kolory i zaokrąglenia rogów; układ ekranów jest wszędzie ten sam.

| ![Rysunek raportu w motywie Północ](themes/polnoc.svg) | ![Rysunek raportu w motywie Żar](themes/zar.svg) | ![Rysunek raportu w motywie Las](themes/las.svg) | ![Rysunek raportu w motywie Czerń OLED](themes/oled.svg) | ![Rysunek raportu w motywie Dzień](themes/dzien.svg) |
|:---:|:---:|:---:|:---:|:---:|
| **Północ** | **Żar** | **Las** | **Czerń OLED** | **Dzień** |
| Granat i fiolet. Domyślny. | Ciepły brąz i róż, mało niebieskiego światła. Do sypialni. | Głęboka zieleń i szałwia. | Czysta czerń. Oszczędza baterię na ekranie OLED. | Jasny, papierowy. Do porannego raportu. |

*To rysunki, a nie zrzuty ekranu.* Skrypt tworzy je z kolorów w [`src/styles.css`](../src/styles.css), więc zgadzają się z prawdziwą paletą. Po zmianie kolorów odśwież je poleceniem:

```bash
node scripts/generate-theme-svgs.mjs
```

Motywy aplikacji na Androida są w [głównym README](../README.pl.md#zrzuty-ekranu).

## Uruchomienie

Potrzebny jest [Bun](https://bun.sh) albo Node.js 22.12 lub nowszy.

```bash
bun install
bun run dev      # wypisze adres do otwarcia
bun run test
bun run build
```

## Dane

Wszystkie noce powstają w [`src/data/mock.ts`](../src/data/mock.ts). Typy z tego pliku (`SnoreEvent`, `SleepStage`, `VitalSample` i `Night`) były wzorem dla modelu danych aplikacji na Androida.

Makieta powstała w [Lovable](https://lovable.dev). Zmiany wypchnięte na połączoną gałąź pojawiają się też w jego edytorze, dlatego nie przepisuj historii, która jest już opublikowana.
