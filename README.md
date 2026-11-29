# H3LM Car — Red Precision

Nowy, niezależny projekt Android dla poziomych jednostek samochodowych Junsun.
Identyfikator: `com.h3lm.car` (oddzielny od poprzedniego launchera).

## Wersja 0.1.0 — fundament

- Dashboard 60/40 z zapisywanymi proporcjami.
- Interaktywna mapa MapLibre i OpenFreeMap, jasny/ciemny motyw.
- GPS: prędkość rzeczywista, dokładność oraz centrowanie mapy. Brak sygnału nie jest zastępowany fikcyjną wartością.
- Multimedia przez Android MediaSession: tytuł, artysta, play/pause, następny/poprzedni.
- Lista zainstalowanych aplikacji, ustawienia oraz możliwość wybrania H3LM jako ekranu HOME.
- Wyszukiwanie miejsc przekazuje zapytanie do zewnętrznej nawigacji przez intent geo.

## Uruchomienie

Android Studio, JDK 17, SDK 35, Gradle 8.9:

```sh
gradle :app:assembleDebug :app:lintDebug
```

GitHub Actions wykona te same kroki oraz udostępni debug APK jako artefakt.
Do multimediów należy nadać aplikacji dostęp do powiadomień, a do GPS dostęp do dokładnej lokalizacji.

## Kolejne etapy

Wbudowane wyszukiwanie i prowadzenie po trasie, ograniczenia prędkości z wiarygodnego źródła, album art,
integracje radia zależne od modelu jednostki oraz edytor widgetów. Nie są częścią tej wersji.
Mapa wymaga połączenia sieciowego. Test na fizycznym radiu jest konieczny przed użyciem podczas jazdy.
Kod został napisany niezależnie; nie zawiera APK ani zasobów Car Nebula.
