# H3LM Car

## 0.9.11 — Compact music browsing and dashboard switch

- Move the dashboard layout switch into the media card header, using a compact icon while preserving the original player layout.
- Rework Spotify recommendations into compact two-column cards with square thumbnails, visible names and clear play/browse actions. Avoid oversized placeholders; translate known category names and retain the mini-player.
- Reduce library artwork size without losing labels and existing playback behavior.


## 0.9.10 — Sport garage and reorganized settings

- Sport vehicle profile: enlarged car artwork, 2×2 editable parameter cards and accent lighting.
- Service dashboard: 3-column reminder cards, previous/next service, real status, history and existing edit forms.
- Reorganize all six settings sections with consistent cards, readable controls and live connection diagnostics; add map theme/follow delay, UI scale, preferred source, default queue and explicit performance choices.

- Add a passive CAN vehicle-interface diagnostic that identifies visible HCN/CarInfo and FYT/SYU applications or Android Automotive capability. It does not claim that telemetry is connected, send commands, use root or simulate data. Native CarInfo can be opened when available.


## 0.9.9 — Independent GPS speed and road-limit diagnostics

- Use direct GPS speed when available; derive only a clearly marked, short-lived estimate from accurate consecutive positions when speed is missing. Suppress estimated overspeed alerts.
- Fetch and match explicit OSM road limits independently of reported speed and heading; reject ambiguous, conditional, lane-specific or unverified limits. Keep location sharing opt-in.
- Display separate speed and road-limit diagnostic status; avoid redundant gauge redraws.


## 0.9.8 — Location follow recovery

- Restore GPS following when opening maps, after temporary gestures or on tapping recenter; keep route-preview behavior and add option to disable automatic gesture recovery.
- Retry location subscriptions when signal is absent and recover recent fixes with missing monotonic timestamps; never infer location or speed.
- Center on real first fix, resume both map providers, and show neutral map before a fix.


## 0.9.7 — Automotive media and performance

- Media hub: recommendations, searchable tracks and playlists, saved library and favorites, persistent mini-player, on-demand queue.
- Cache cover artwork separately from API requests; skip stale image jobs, reduce hidden UI work, throttle camera following and connectivity checks.
- Preserve six settings cards and improve touch focus; add selectable performance mode. Smoke test checks settings navigation and media search.


## 0.9.6 — GPS diagnostics and lightweight dashboard

- Request both precise and approximate Android location permissions and expose a direct recovery path through application/location settings. Subscribe to available Android providers and Google fused location; reject stale or insufficiently accurate speed data.
- Add a Connections Center under General and System with live GPS, Google map, Spotify, network, Bluetooth and media-session status, configuration actions and on-demand checks. Do not display API keys or tokens.
- Add one-tap Dashboard swap, stored locally, retaining the speedometer and replacing the map renderer in music mode with current guidance text; stop hidden map views while keeping navigator guidance active.
- Show the actual installed version in About.
- Verify upgrade from 0.9.5 and persisted Dashboard mode on Android emulator.

## 0.9.5 — cleaner map and Spotify collections

- Enlarge map destination search by 25% on both Dashboard and Navigation; move the three translucent controls to the lower map edge.
- In split navigation, suppress the duplicate native ETA independently of maneuver availability. Display a green maneuver card with the SDK bitmap or a direction glyph derived from the documented maneuver value; retain native instructions whenever the replacement cannot convey a reliable maneuver.
- Keep the Google speed-limit sign; simplify the dashboard guidance overlay.
- Remove the redundant Albums tab. Native browse categories and playlist collections use artwork tiles; missing artwork uses a neutral icon instead of repeating the H3LM logo. When saved playlists are unavailable, distinguish recommended collections and Radio from saved playlists, with a retry option.
- Preserve package and signed update from 0.9.4.

## 0.9.4 — live guidance panel and Spotify authorization

- Split Navigation into a 70/30 map and route information panel only while a route is active; show distance to maneuver, actual Google maneuver bitmap, road name, destination, remaining distance, ETA and stop action. Native navigation header remains if the documented turn-by-turn feed is absent or stale.
- Keep native Google speed limit sign visible when guidance provides it; optional advisory OSM speed sign in the side panel only with a fresh, unambiguous match.
- Spotify PKCE reauthorization requests App Remote and library/playback scopes; retain old session until successful token exchange, provide Android registration instructions and retry, retain approved native connection preference for silent reconnect.
- Empty Spotify results distinguish API availability from user library contents; allow refresh and reauthorization. Spotify Development Mode restrictions remain.
- Preserve signed upgrade from 0.9.3.

## 0.9.3 — Spotify native connection and map controls

- Add official Spotify App Remote automotive recommendations and navigable collections in "Dla Ciebie". Availability is determined by Spotify, including Radio content.
- Play directly through installed Spotify when connected; preserve existing OAuth library and Web API playback.
- Move translucent zoom and location controls into a compact horizontal group above the lower map edge, away from the native compass.
- Replace the recenter dot with a vector location pin.
- Preserve package and pinned signing; validate update from 0.9.2.


## 0.9.2 — integrated destination search and Spotify library polish

- Replace system search dialogs with an in-launcher panel: Places API (New) suggestions, address fallback, user-defined Home/Work, local query history, keyboard and voice search when installed.
- Keep searches and route selection inside H3LM; no automatic diversion to external search apps. Google account history is not imported.
- Distinguish saved albums from albums derived from liked tracks when no albums have been saved.
- Respect Spotify's development-mode playlist item restrictions with a clear explanation and a single direct Spotify fallback action. Keep supported collection playback.
- Unified library background, compact track rows, artwork, duration, now-playing highlight and three-dot actions; album and playlist grid.
- Ambient only in player and dashboard, blended across the body with reduced saturation and edge fade.
- Preserve permanent signing and verify upgrading from 0.9.1 with existing data.

## 0.9.1 — navigation, multimedia and garage feedback

- Cancel active and pending Google routes directly; compact dashboard ETA, unobstructed SDK maneuver header, and translucent map controls.
- Restore last known GPS camera position and recenter at useful zoom; retain the selected map theme.
- Album-derived ambient wash in both the dashboard and fullscreen player; no separate rectangular backdrop or launcher wave under the player.
- Spotify's refresh session is encrypted with Android Keystore and restored after app restart. Albums and playlists use artwork grids, tracks use compact lists, and pages load as the user scrolls. Open playlists in Spotify if the API does not permit access to their items.
- Six selectable app-page transitions, preview and compact page count.
- New bright blue Octavia cutout and editable Dutch plate drawn from local vehicle profile.
- Keep package com.h3lm.car and the pinned permanent signing certificate. Upgrade from 0.9.0 without removing app data.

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

