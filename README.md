# H3LM Car — Red Precision

## Test Lab

- Podgląd interfejsu: https://h3lm-car-preview.cherishedpigeon4.chatgpt.site (symulacja wizualna, nie odczytuje GPS ani aktywnych sesji).
- GitHub Actions: po kompilacji i lint uruchamia emulator Androida 14, instaluje APK i zachowuje zrzut oraz logi.
- Stały podpis: właściciel repozytorium przechowuje klucz PKCS12 poza repozytorium i dodaje GitHub Actions secrets: H3LM_SIGNING_B64 (base64 pliku), H3LM_SIGNING_PASSWORD, H3LM_SIGNING_ALIAS (domyślnie h3lm), opcjonalnie H3LM_SIGNING_KEY_PASSWORD. Od wersji 0.9.0 podpisany APK powstaje tylko na gałęzi wydania z kluczem zgodnym z przypiętym certyfikatem SHA-1 `89:F1:95:B8:0E:5F:01:CD:07:CB:88:33:A8:2C:3E:31:50:BF:6A:FA`. Bez klucza CI sprawdza kompilację bez podpisu i nie udostępnia APK. Jednorazowa reinstalacja z 0.8.0 jest konieczna; najpierw wyeksportuj dostępne ustawienia. Kolejne wersje z tym samym podpisem i rosnącym versionCode instalują się jako aktualizacje.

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
