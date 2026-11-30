# H3LM Car — Red Precision

## Test Lab

- Podgląd interfejsu: https://h3lm-car-preview.cherishedpigeon4.chatgpt.site (symulacja wizualna, nie odczytuje GPS ani aktywnych sesji).
- GitHub Actions: po kompilacji i lint uruchamia emulator Androida 14, instaluje APK i zachowuje zrzut oraz logi.
- Stały podpis: właściciel repozytorium przechowuje klucz PKCS12 poza repozytorium i dodaje GitHub Actions secrets: H3LM_SIGNING_B64 (base64 pliku), H3LM_SIGNING_PASSWORD, H3LM_SIGNING_ALIAS (domyślnie h3lm), opcjonalnie H3LM_SIGNING_KEY_PASSWORD. Bez nich build jest podpisany tymczasowym kluczem debug. Po przejściu na stały podpis może być potrzebna jedna reinstalacja; wszystkie następne wersje z tym samym kluczem mogą być aktualizowane.

Nowy, niezależny projekt Android dla poziomych jednostek samochodowych Junsun.
Identyfikator: `com.h3lm.car` (oddzielny od poprzedniego launchera).

## Wersja 0.6.0 — Harmonogram i biblioteka

- Profil Octavia III 1.6 TDI: ręczny przebieg, edytowalne interwały kilometrowe i czasowe, historia serwisu oraz ważność APK i ubezpieczenia.
- Wstępne interwały QI4 dla europejskiego profilu CRKB; koniecznie potwierdzić kod silnika/VIN i książkę serwisową. Nieznany przebieg lub termin pozostaje niewypełniony.
- Muzyka: zakładki Odtwarzacz, Albumy, Playlisty i Ulubione H3LM. Pełną zewnętrzną bibliotekę otwiera odpowiednia aplikacja; dane dostępne z sesji są prezentowane w H3LM.

## Wersja 0.5.1 — Muzyka

- Pełnoekranowy odtwarzacz z większą okładką, rozmytym tłem z okładki i uporządkowanym sterowaniem.
- Automatyczne podświetlenie źródła aktywnej sesji, bezpośrednie otwieranie przypisanych aplikacji.
- Przypisania radia, Bluetooth i odtwarzacza lokalnego można zmienić w System → Dźwięk.
- Kolejka z dostępnych okładek i uproszczonymi wierszami.

## Wersja 0.5.0 — Personalizacja

- Sześć palet z trybem dziennym, nocnym lub automatycznym wg godziny.
- Trzy presety dashboardu i osiem wybieralnych widżetów; edytor kolejności oraz proporcji.
- Garaż: zintegrowana grafika pojazdu, dystans, czas i średnia, trzy niezależne terminy serwisowe.
- Kolejka multimediów i opcje losowania/powtarzania, jeśli aktywna sesja je udostępnia.
- Skróty do źródeł Spotify, YouTube Music, Bluetooth, radia i plików lokalnych. Pliki otwiera zainstalowany odtwarzacz.

- Uproszczony garaż z wizualizacją Octavii, profilem, terminem serwisu oraz skrótami mapy i radia.
- Opcjonalny pomiar ostatniej podróży GPS, tylko w trakcie korzystania z H3LM, bez zapisu lokalizacji i śladu trasy.
- Usunięto formularze kosztów i rachunków z interfejsu.

- Nowy kompaktowy pasek ikon, wspólny nagłówek, cyfrowy zegar GPS z segmentowym łukiem.
- Czytelniejsza mapa Fiord, półprzezroczyste kontrolki i karta celu tylko po jego wybraniu.
- Pełny ekran muzyki z okładką, paskiem postępu, czasem i wyborem źródła.
- Ujednolicone kafelki aplikacji z wyszukiwaniem i filtrem ulubionych.
- Ustawienia pogrupowane w kategorie.

- Dashboard 60/40 z zapisywanymi proporcjami.
- Interaktywna mapa MapLibre i OpenFreeMap, jasny/ciemny motyw.
- GPS: prędkość rzeczywista, dokładność oraz centrowanie mapy. Brak sygnału nie jest zastępowany fikcyjną wartością.
- Multimedia przez Android MediaSession: tytuł, artysta, play/pause, następny/poprzedni.
- Lista zainstalowanych aplikacji, ustawienia oraz możliwość wybrania H3LM jako ekranu HOME.
- Wyszukiwanie miejsc przez Android Geocoder, z możliwością otwarcia zewnętrznej nawigacji.
- Opcjonalny podgląd trasy OSRM po potwierdzeniu wysłania pozycji i celu (serwer demonstracyjny, nie nawigacja na żywo).
- Okładki i osobny widok multimediów; opcjonalna pogoda Open-Meteo; profil pojazdu i dziennik serwisowy przechowywany lokalnie.
- Presety proporcji Dashboardu i przełączniki widgetów.
- Skróty Spotify i konfigurowalny skrót natywnej aplikacji radia, przypinanie ulubionych aplikacji, jasność ekranu H3LM.

## Uruchomienie

Android Studio, JDK 17, SDK 35, Gradle 8.9:

```sh
gradle :app:assembleDebug :app:lintDebug
```

GitHub Actions wykona te same kroki oraz udostępni debug APK jako artefakt.
Do multimediów należy nadać aplikacji dostęp do powiadomień, a do GPS dostęp do dokładnej lokalizacji.

## Kolejne etapy

Prowadzenie po trasie w aplikacji, ograniczenia prędkości z wiarygodnego źródła,
integracje fabrycznego radia zależne od modelu jednostki oraz pełny edytor drag & drop widgetów wymagają dalszej implementacji.
Mapa wymaga połączenia sieciowego. Test na fizycznym radiu jest konieczny przed użyciem podczas jazdy.
Kod został napisany niezależnie; nie zawiera APK ani zasobów Car Nebula.

## Test na Junsun (na postoju)

1. Zainstaluj debug APK i uruchom jako zwykłą aplikację przed wyborem ekranu HOME.
2. Sprawdź mapę, zmianę motywu, zoom i dostęp GPS.
3. Przyznaj dostęp multimedialny w ustawieniach H3LM, włącz Spotify i sprawdź sterowanie oraz okładkę.
4. Przypisz fabryczne radio w System → Wybierz aplikację radia, sprawdź skrót.
5. Sprawdź zmianę układu, jasność, pogodę, listę aplikacji i zapis wpisu w Garażu.
6. Sprawdź wyszukiwanie, podgląd trasy i przejście do właściwej nawigacji.
7. Dopiero po sprawdzeniu wybierz H3LM jako ekran główny; w razie problemów wróć do fabrycznego launchera z ustawień Android.
### Spotify App Remote

Multimedia → Dla Ciebie connects to the installed Spotify Android application using
the official App Remote SDK 0.8.0. The build fetches the official AAR from
https://github.com/spotify/android-sdk/releases/tag/v0.8.0-appremote_v2.1.0-auth .
For a local build, place that release's `spotify-app-remote-release-0.8.0.aar`
in `app/libs/`. Use the existing Spotify client ID and configure Android package
`com.h3lm.car`, its approved signing SHA-1 and existing redirect URI
`http://127.0.0.1:8765/callback` in Spotify Developer.

Implementation references: https://github.com/spotify/android-sdk (official
sample), https://github.com/CrsMthw/Lyra (MIT architecture reference),
https://github.com/wwdrew/expo-spotify-sdk (SDK integration reference).
H3LM uses only documented APIs. Automotive recommendations are not a complete
replica of Spotify's private library; playlist item access remains subject to
Spotify API permissions. The existing Web API library and encrypted session
are preserved.
