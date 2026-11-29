# H3LM Car

## 0.9.0 — UI refinement and persistent signing transition

- Responsive landscape dimensions and adaptive labels; symmetric settings cards.
- Garage now has separate Vehicle and Service tabs, with a 1645×956 transparent blue Octavia illustration and unchanged service records/profile.
- Animated digital segmented GPS gauge, alternate styles retained, road-limit display retained.
- Larger album artwork, smooth color-derived ambient backdrop, thinner tabs and unframed transport icons.
- Google Navigation uses the SDK's tilted follow-camera during guidance; duplicate recenter controls disabled and connection status exposed. Actual Google service still needs device authorization.
- Installed-app grid stays 6×2 with larger original icons, adaptive multi-line captions, swipe pages and compact indicators.
- No package, preference schema or credential-store changes; existing data is retained if Android accepts the update.
- **Signing transition:** the owner approved a one-time reinstall because the previous temporary signing private key was unavailable. Future signed builds must match persistent SHA-1 89:F1:95:B8:0E:5F:01:CD:07:CB:88:33:A8:2C:3E:31:50:BF:6A:FA. Without the matching configured key the CI performs unsigned verification only. No private material is stored in git. Back up settings before uninstalling; not all data is exportable.

## 0.8.0 — premium native UI and service integrations

- Actual Android layouts: ambient theme-colored wave, gradient cards, rounded rail selection, status indicators, settings landing grid, twelve larger installed-app icons with swipe pages and compact page indicator.
- Dashboard retains the 60/40 split and widget preferences. GPS gauge uses a 0–260 scale and an animated pointer. Music artwork opens the player; larger art, full-width progress, larger controls, 65/35 queue layout.
- Official Google Navigation SDK 7.6 (includes Maps), target/compile SDK 36. Enter the project-restricted key locally in Settings → Navigation → Google Maps. Google Play Services, enabled Navigation SDK, billing, matching signing fingerprint, and user acceptance of Google terms required. The previous map remains the fallback when Google is unconfigured. No API key checked in.
- Spotify Web API with authorization code + PKCE, read-only private library access and supported playback requests. Register `http://127.0.0.1:8765/callback` in the Spotify developer dashboard, add the user to the allowlist, and enter the Client ID in Settings → Multimedia → Spotify. Tokens only live in memory; reauthorize after an app-process restart. No client secret or mock library.
- Real emulator captures of six sections and appearance are requested by the CI script. The Android immersive first-use message is suppressed only on CI devices.
- Stable installation over earlier versions requires the same signing key. An old temporary debug private key cannot be reconstructed from an APK.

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
