<div align="center">

<img src="docs/icon/icon.svg" width="96" alt="">

# Chrapak

**Nagrywa chrapanie w nocy, a rano pokazuje, ile go było, kiedy i jak brzmiało.**

[🇬🇧 English](README.md) · 🇵🇱 Polski

[![Web CI](https://github.com/pi0trdotsys/Chrapak/actions/workflows/web-ci.yml/badge.svg)](https://github.com/pi0trdotsys/Chrapak/actions/workflows/web-ci.yml)
[![Wydanie](https://img.shields.io/github/v/release/pi0trdotsys/Chrapak)](https://github.com/pi0trdotsys/Chrapak/releases/latest)
![Android 8+](https://img.shields.io/badge/Android-8%2B-3DDC84?logo=android&logoColor=white)
[![Licencja](https://img.shields.io/github/license/pi0trdotsys/Chrapak)](LICENSE)
[![OpenSSF Scorecard](https://img.shields.io/ossf-scorecard/github.com/pi0trdotsys/Chrapak)](https://scorecard.dev/viewer/?uri=github.com/pi0trdotsys/Chrapak)

[**Pobierz**](https://github.com/pi0trdotsys/Chrapak/releases/latest) · [Historia zmian](https://github.com/pi0trdotsys/Chrapak/releases) · [Zgłoś problem](https://github.com/pi0trdotsys/Chrapak/issues)

</div>

Połóż telefon przy łóżku i idź spać. Chrapak, aplikacja na Androida, słucha przez całą noc, zapisuje krótkie klipy z chrapaniem, a rano ma gotowy raport. Dźwięk jest analizowany na telefonie i nigdzie nie jest wysyłany.

Jeśli Twój pierścień albo opaska zapisuje dane w Health Connect, raport pokaże chrapanie obok faz snu, saturacji (SpO₂) i tętna. Aplikacja mówi po polsku i po angielsku: tak jak telefon albo tak, jak wybierzesz w ustawieniach. W repozytorium jest też jej [interaktywna makieta](docs/mockup.pl.md), która działa w przeglądarce.

## Zrzuty ekranu

| ![Ekran Noc podczas nasłuchu: okrągły przycisk zatrzymania, czas i poziom dźwięku w pokoju](docs/screens/noc-nasluch.png) | ![Ekran Raport: wynik, czas chrapania, część nocy i liczba epizodów](docs/screens/raport.png) | ![Analiza jednego nagrania: przebieg z zaznaczonymi 12 chrapnięciami, rytm i najdłuższa przerwa](docs/screens/analiza.png) |
|:---:|:---:|:---:|
| Nasłuch | Poranny raport | Analiza jednego nagrania |

<details>
<summary>Więcej ekranów</summary>

| ![Ekran Noc w czuwaniu: nasłuch włączy się sam o 23:00](docs/screens/noc-spoczynek.png) | ![Lista kontrolna przed nocą: mikrofon, powiadomienia, wyjątek od oszczędzania baterii, ładowarka](docs/screens/noc-gotowosc.png) | ![Oś czasu nagrania i najdłuższy epizod](docs/screens/raport-os-czasu.png) |
|:---:|:---:|:---:|
| Czuwanie | Lista kontrolna przed nocą | Oś czasu i wnioski |
| ![Lista nagrań z przyciskami: odtwórz, analiza, zachowaj, usuń](docs/screens/nagrania.png) | ![Co usłyszał model YAMNet: szansa na chrapanie sekunda po sekundzie i najczęstsze dźwięki](docs/screens/analiza-model.png) | ![Ustawienia automatycznego nasłuchu: godziny i wykrywanie drzemek](docs/screens/ustawienia.png) |
| Nagrania | Co usłyszał model | Automatyczny nasłuch |
| ![Lista siedmiu motywów w ustawieniach](docs/screens/ustawienia-wyglad.png) | ![Widżet w czterech stanach: wyłączony, czuwam, sprawdzam, nasłuch](docs/screens/widget-stany.png) | ![Chip z ikoną księżyca i czasem w pasku stanu](docs/screens/live-update-chip.png) |
| Motywy w ustawieniach | Widżet | Stan na żywo, Android 16 lub nowszy |

![Ekran Noc w sześciu motywach: Ciemny, Jasny, Material You, Żar, Las, Czerń OLED](docs/screens/motywy-noc.png)

![Raport w tych samych sześciu motywach](docs/screens/motywy-raport.png)

Ekran Noc i raport, od lewej: Ciemny, Jasny, Material You, Żar, Las i Czerń OLED. Siódmy motyw, Systemowy, wybiera Jasny albo Ciemny zgodnie z telefonem. Material You bierze kolory z tapety i wymaga Androida 12 lub nowszego.

</details>

*Zrzuty z telefonu z listopada 2026, z kilkuminutowej próby z naśladowanym chrapaniem, więc to nie jest prawdziwa noc. Od tego czasu aplikacja się zmieniła: tak krótkie nagranie nie dostaje już wyniku. Widżet i chip w pasku stanu pochodzą z emulatora, więc na telefonie mogą wyglądać trochę inaczej.*

## Funkcje

- **Zapisują się tylko krótkie klipy.** Rano słuchasz chrapania, a nie ośmiu godzin ciszy.
- **Włącza się i wyłącza bez Ciebie.** Raz ustawiasz godziny, a telefon co noc słucha w tym oknie, także przy wygaszonym ekranie.
- **Zauważa drzemki.** Gdy poza tymi godzinami telefon leży nieruchomo, Chrapak sprawdza po dźwięku, czy śpisz. Drzemkę możesz też włączyć z Szybkich ustawień.
- **Głośny oddech to nie chrapanie.** Ma w raporcie osobny czas i nie podnosi wyniku. Gdy poprawisz ocenę kilku nagrań, granica między nimi dopasuje się do Ciebie.
- **Raport z każdej nocy.** Wynik od 0 do 100, czas chrapania, liczba epizodów i oś czasu z fazami snu, SpO₂ i tętnem.
- **Nagrania, które możesz sprawdzić.** Odtwarzaj je, zachowuj, oznaczaj fałszywe, udostępniaj i usuwaj. Analiza pokazuje rytm, przerwy i to, co model słyszał sekunda po sekundzie.
- **Używanie telefonu się nie liczy.** Gdy go używasz, oglądasz film albo rozmawiasz, nic nie zapisuje się jako chrapanie. Pięć minut po odłożeniu telefonu nasłuch wraca, nawet jeśli dalej gra biały szum.
- **Pusty raport sam się tłumaczy.** Zobaczysz, jak długo telefon słuchał, co odrzucił i dlaczego. Tryb diagnostyczny zachowuje odrzucone dźwięki z jednej nocy, żeby można było ich posłuchać.
- **Powiadomienia z osobnymi przełącznikami.** Ciche podsumowanie po nocy, podsumowanie tygodnia w niedzielę i przypomnienie o ładowarce pół godziny przed startem.
- **Widżet, stan na żywo i siedem motywów.** Wśród nich Material You i czysta czerń na ekrany OLED.

## Jak zacząć

### Instalacja

1. Na telefonie z Androidem 8 lub nowszym pobierz plik APK z [najnowszego wydania](https://github.com/pi0trdotsys/Chrapak/releases/latest) i go otwórz. Za pierwszym razem Android poprosi o zgodę na instalację.
2. Otwórz Chrapaka, dotknij **Rozpocznij nasłuch** i zgódź się na mikrofon i powiadomienia.
3. Żeby nasłuch startował sam, wejdź w **Ustawienia**, włącz **Automatyczny nasłuch** i ustaw swoje godziny.
4. W tym samym miejscu, w części **Oszczędzanie baterii**, dotknij **Zezwól na pracę w tle**. Na telefonie Xiaomi albo POCO włącz też Autostart i ustaw baterię na „Bez ograniczeń”. Bez tego telefon może opóźnić albo pominąć start.
5. Podłącz telefon do ładowarki i połóż go przy łóżku. W bardzo cichej sypialni pomaga **Kalibracja pokoju** w ustawieniach.

### Aktualizacja

Pobierz nowszy plik APK z [wydań](https://github.com/pi0trdotsys/Chrapak/releases/latest) i go otwórz. Nagrania i ustawienia zostają. Tylko wersje starsze niż 1.9.0 trzeba najpierw odinstalować, co usuwa nagrania, bo były podpisane innymi kluczami. Od pierwszej wersji po 1.10.0 aplikacja sama pokazuje też nowe wersje i instaluje je, gdy się zgodzisz. Raz na dobę sprawdza też w tle i wysyła jedno powiadomienie na wersję: z listą zmian i przyciskiem **Zaktualizuj**; wyłączysz je przełącznikiem w sekcji **Aktualizacje**. W trakcie nagrywania nocy niczego nie pokazuje ani nie instaluje.

### Sprawdzenie, skąd pochodzi plik

Wydania nowsze niż 1.10.0 mają poświadczenie: podpisany zapis, z którego commita i w którym workflow powstał plik APK. Pobrany plik sprawdzisz w [GitHub CLI](https://cli.github.com/) 2.49.0 lub nowszym:

```bash
gh attestation verify chrapak-X.Y.Z.apk --repo pi0trdotsys/Chrapak
```

Jeśli polecenie się powiedzie, plik jest dokładnie tym, co zbudował workflow tego repozytorium. Lista zależności obok (`chrapak-X.Y.Z.sbom.cdx.json`) to zwykły załącznik bez poświadczenia.

### Budowanie ze źródeł

Potrzebne są JDK 17 lub nowsze i Android SDK (platforma 37). Ścieżkę do SDK wpisz w `android/local.properties` jako `sdk.dir=<ścieżka>`. Modelu YAMNet nie ma w repozytorium, a build bez niego się zatrzyma, dlatego skrypt go pobiera i sprawdza sumę SHA-256.

```bash
git clone https://github.com/pi0trdotsys/Chrapak.git
cd Chrapak/android
./scripts/fetch-yamnet.sh
./gradlew :app:assembleDebug
```

Plik APK powstaje w `android/app/build/outputs/apk/debug/app-debug.apk`. Podpis i build wydania opisuje [`android/README.md`](android/README.md).

## Jak działa wykrywanie

Telefon pracuje całą noc, więc pierwszy krok jest jak najtańszy:

1. **Cały czas słucha prosta bramka.** Porównuje energię dźwięku w paśmie 100–2000 Hz z tym, jak cicho jest w pokoju. Żaden model jeszcze nie działa.
2. **Gdy bramka się otworzy, budzi się model.** Mniej więcej co sekundę YAMNet, model rozpoznający dźwięki, ocenia, czy słyszy chrapanie, oddech, mowę, telewizję czy coś innego.
3. **Każdy epizod jest oceniany na końcu.** To chrapanie, jeśli wygrało z oddechem w co najmniej 60% sekund, w których było wyraźnie słychać jedno albo drugie; Twoje poprawki przesuwają tę granicę. Pozostałe wyraźne epizody to głośny oddech. Mowa, telewizja, szelest i kaszel są odrzucane bez zapisu dźwięku.
4. **Do pamięci telefonu trafiają tylko klipy.** Aplikacja zawsze pamięta ostatnie 5 sekund, więc klip zaczyna się tuż przed dźwiękiem. Klipów z głośnym oddechem i z dźwiękami, których model nie był pewny, zostaje najwyżej po 10 na noc. Po tygodniu znikają, chyba że je zachowasz.

Wynik to udział chrapania w nocy: 30% i więcej daje 100. Nagrania krótsze niż 30 minut nie dostają wyniku. Każdy etap, razem z pomiarami, opisuje [`android/README.md`](android/README.md).

## Automatyczny nasłuch

- **W nocy.** W czuwaniu mikrofon jest wyłączony. Chrapak włącza go na początku Twoich godzin, domyślnie 23:00–07:00, i wyłącza na końcu.
- **Podczas drzemek.** Gdy poza tymi godzinami ekran jest wygaszony od 15 minut, a telefon leży nieruchomo, aplikacja słucha przez najwyżej 20 minut. Mowa, telewizja albo kroki odwołują drzemkę, a chrapanie lub spokojny oddech ją potwierdzają. Drzemka kończy się po włączeniu ekranu albo po 3 godzinach.
- **Ręcznie.** Na Androidzie 10 lub nowszym dodaj do Szybkich ustawień kafelek **Chrapak**. Jedno dotknięcie włącza nasłuch na 3 godziny albo do następnego dotknięcia.
- **Na ekranie głównym.** Widżet mówi, czy Chrapak słucha, czuwa, sprawdza drzemkę, czy jest wyłączony. Na Androidzie 16 lub nowszym w pasku stanu pojawia się też chip z czasem, a przy drzemce dopiero po jej potwierdzeniu.
- **Po restarcie.** Po ponownym uruchomieniu telefonu albo aktualizacji aplikacji otwórz raz Chrapaka, bo Android nie pozwala mu włączyć mikrofonu z tła. Przypomni o tym powiadomienie.

## Dane o śnie z pierścienia lub opaski

W ustawieniach, w części **Źródła danych**, dotknij **Połącz Health Connect**. Chrapak czyta fazy snu, tętno i SpO₂ ze wszystkich aplikacji, które je tam zapisują, i pokazuje, co zapisała każda z nich i z jakim opóźnieniem.

- **RingConn Gen 2 Air** zapisuje wszystkie trzy rodzaje danych, ale wiele godzin później. Oś czasu uzupełnia się więc w ciągu dnia, a pierścień nie podpowie aplikacji, że właśnie zasypiasz.
- **Xiaomi Smart Band 10** miała być drugim źródłem, ale w próbach nic nie zapisała w Health Connect.

## Interaktywna makieta

Ekrany powstały najpierw jako strona internetowa z 30 nocami zmyślonych danych. Ma ona też to, czego w aplikacji jeszcze nie ma: trendy i oznaczenia takie jak alkohol czy późny posiłek.

![Raport w makiecie: wynik 36, statystyki i oś czasu całej nocy z fazami snu, chrapaniem, SpO₂ i tętnem](docs/mockup/raport-szeroki.png)

*Raport w makiecie, od góry: wynik, statystyki i oś czasu z fazami snu, chrapaniem, SpO₂ i tętnem. Dane są zmyślone; to nie jest aplikacja ani prawdziwa noc.*

Pozostałe ekrany, motywy i sposób uruchomienia są na [osobnej stronie](docs/mockup.pl.md).

## Prywatność

- **Bez konta, bez reklam i bez analityki.** Wersje do 1.10.0 w ogóle nie proszą Androida o dostęp do internetu. Nowsze używają go tylko do jednego: żeby sprawdzić, czy na GitHubie jest nowa wersja (po otwarciu i raz na dobę w tle), i ją pobrać.
- **Nagrania zostają w prywatnej pamięci aplikacji.** Nie obejmuje ich kopia zapasowa Androida, a odinstalowanie aplikacji je usuwa. Klip opuszcza aplikację tylko wtedy, gdy go udostępnisz albo zapiszesz jako plik.
- **Dane o zdrowiu są tylko odczytywane, nigdy zapisywane,** i tylko za Twoją zgodą. Możesz ją cofnąć w Health Connect.

## Technologie

- **Aplikacja:** Kotlin, Jetpack Compose, Room, LiteRT z modelem YAMNet, Health Connect, usługa pierwszoplanowa z mikrofonem. `minSdk` 26, `targetSdk` 37.
- **Makieta:** React 19, TanStack Start, Tailwind CSS 4, Recharts, Vite i Bun.
- **Wydania:** GitHub Actions testuje, buduje i podpisuje plik APK dla każdego tagu z wersją.

## Dla deweloperów

Testy aplikacji uruchamia CI podczas budowania wydania, a sprawdzenie makiety przy każdym pull requeście:

```bash
# aplikacja, w android/, po pobraniu modelu
./gradlew :app:testDebugUnitTest

# makieta, w głównym katalogu
bun install --frozen-lockfile
bun run lint
bun run test
bun run build
```

| Ścieżka | Co tam jest |
|---|---|
| `android/` | Aplikacja. Jej [README](android/README.md) opisuje wykrywanie, pracę w tle, zużycie energii i podpis |
| `src/` | Makieta |
| `docs/` | Zrzuty ekranu, ikona i [strona o makiecie](docs/mockup.pl.md) |

### Współtworzenie

Tytuły commitów i pull requestów mają format [Conventional Commits](https://www.conventionalcommits.org/), bo [release-please](https://github.com/googleapis/release-please) tworzy z nich wersje, listę zmian i tagi. Zasady są w pliku [CONTRIBUTING.md](CONTRIBUTING.md) (po angielsku). Repozytorium jest połączone z [Lovable](https://lovable.dev), więc nie przepisuj historii, która jest już opublikowana.

## Status projektu

Projekt aktywny. Znane ograniczenia:

- **Najnowsze części czekają na wydanie.** Odróżnianie chrapania od głośnego oddechu, diagnostyka i usuwanie całej nocy trafią do pierwszej wersji po 1.10.0.
- **Wykrywanie jest jeszcze dostrajane.** Jego progi pochodzą z krótkich prób i kilku nocy jednej osoby, więc zanim wyciągniesz wnioski, posłuchaj klipów.
- **Aplikacja była sprawdzana na jednym telefonie,** POCO z Androidem 17. Automatyczne wykrycie drzemki od początku do końca nie jest na nim potwierdzone, a widżet był sprawdzany tylko na emulatorze.
- **Zużycie baterii przez całą noc nie jest zmierzone.** Zostaw telefon na ładowarce.
- **Klipy z chrapaniem zajmują miejsce.** Nie są skompresowane: godzina chrapania to ok. 115 MB i zostaje, dopóki jej nie usuniesz.
- **Głośność jest podana w dBFS,** względem mikrofonu telefonu. To nie są decybele zmierzone w pokoju.

## Licencja

[MIT](LICENSE). Model [YAMNet](https://github.com/tensorflow/models/tree/master/research/audioset/yamnet) pochodzi od Google i ma własną licencję, Apache 2.0. Makieta powstała w [Lovable](https://lovable.dev).

Chrapak pokazuje obserwacje, a nie diagnozę. Jeśli widzisz długie przerwy między chrapnięciami albo budzisz się z dusznością, porozmawiaj z lekarzem.
