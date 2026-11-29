# H3LM Car

## 0.7.0 — modernization, phase 1

- Red Precision palette, adaptive side rail, compact source selector, open player from artwork.
- Six settings categories, local JSON export/import (explicit allowlist; no credentials).
- Optional OSM speed-limit display without an active route: numeric tags, heading and geometry matching, ambiguous roads return unknown. Location is requested only while foregrounded and the feature is enabled. Data is advisory and can be missing or outdated.
- Three gauge styles and optional overspeed highlighting with tolerance.
- Twelve-app pages, search, favorites, hide/restore, system app details.
- Service-only garage; old inspection/insurance preference records are retained but not shown. Orange upcoming and red overdue.

### Remaining work / constraints

- Existing MapLibre/OpenFreeMap and OSRM preview + external navigation remain operational paths. Native Google Navigation SDK requires a project with enabled APIs, billing and package/certificate-restricted key. It includes its own Maps SDK; do not add the standalone Google Maps SDK alongside it. No key or billing changes made.
- Spotify full library requires a registered client ID, official PKCE authorization, account access and Spotify's applicable quota mode; existing MediaSession and source app links remain. No credentials in repository.
- Full graphical drag/resize/undo dashboard editor, richer theme backgrounds, native library, release updater, audio alerts, and hardware-specific verification are not implemented in this phase.
- Verify Android permissions, GPS and real road data, source switching, layout at small resolutions and profile migration on the Junsun. Development APK signing remains temporary until owner configures stable signing.
