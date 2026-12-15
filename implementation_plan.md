# Lumen — Implementation Plan

> A screen-by-screen, phase-by-phase plan to build the app end to end, with testing in every phase.
> Source of truth for decisions: `PROJECT.md`. Visual source of truth: `reference-screens/`.
> Update the **Phase Tracker** below and the changelog in `PROJECT.md` at the end of every phase.

---

## 0. How to Use This Plan

1. Work through the phases **in order**. Each one depends on the phases before it.
2. Each phase has: **Goal → Prerequisites → Tasks → Screen specs → Tests → Definition of Done (DoD)**.
3. Don't start the next phase until every DoD box in the current phase is ticked.
4. Every screen spec names its reference image. Build the screen, run it on a device, and compare it side by side with that image (see §4.4).
5. Endpoint names and library versions here are from knowledge up to mid-2026. Phase 3 starts with a verification spike that confirms them against the live docs.

### Phase Tracker

| Phase | Name | Screens | Status |
|---|---|---|---|
| 0 | Prerequisites & decisions | — | ☑ 2026-12-09 |
| 1 | Project scaffold & tooling | — | ☑ 2026-12-09 (device check deferred to the user) |
| 2 | Design system + bubbly motion engine | Component gallery | ☑ 2026-12-09 (device feel check deferred to the user) |
| 3 | Data layer (Audius, Jamendo, Room, DataStore) | — | ☑ 2026-12-10 (on-device check of the Lumen Data screen deferred to the user) |
| 4 | Playback engine + system media controls | 36 | ☑ 2026-12-10 (built and tested; the notification and lock-screen DoD item, Bluetooth and call handling await the user's on-device check) |
| 5 | App shell, splash, onboarding | 01, 02, 03 | ☑ 2026-12-10 (flow verified in a Robolectric end-to-end test; the feel on the phone awaits the user's check) |
| 6 | Home & Made for you | 04, 23 | ☑ 2026-12-10 (mix engine, both screens and tests done; live data from both sources on the phone awaits the user's check) |
| 7 | Search & genres | 05, 06, 07, 35c | ☑ 2026-12-10 (search, genre pages and tests done; live data on the phone awaits the user's check) |
| 8 | Content detail pages | 10, 11, 12, 25 | ☑ 2026-12-10 (playlist, album, artist and credits pages with tests done; live Audius and Jamendo content on the phone awaits the user's check) |
| 9 | Player experience | 13, 14, 15, 16, 26, 27, 28 | ☑ 2026-12-10 (all seven screens, tests and parity done; the gesture feel at 120 Hz, Bluetooth switching and sharing to real apps await the user's check on the phone) |
| 10 | Library & playlists | 08, 09, 17, 18, 19, 20, 35b | ☑ 2026-12-10 (library, Liked Songs, add/create/edit playlist and history with tests and parity done; the photo picker, keyboard and drag feel await the user's check on the phone) |
| 11 | More sources: JioSaavn, YouTube Music, YouTube, Spotify import, Last.fm | Sources screen, Import sheet (no reference images) | ☑ 2026-12-14 (JioSaavn and YouTube Music verified live; Spotify and Last.fm built and tested against doc fixtures but await the user's own keys; playback on the phone awaits the user's check) |
| 12 | Offline, downloads, storage | 21, 33, 35a | ☑ 2026-12-14 (download engine, all three screens, tests and parity done; real downloads from all four sources verified live; airplane-mode playback and the `adb shell du` comparison on the phone await the user's check) |
| 13 | Profile, stats, What's new | 22, 24, 30 | ☑ 2026-12-14 (stats, all three screens, the release check, tests and parity done; tilt parallax, the photo picker, sharing to real apps, the system notification and a check against real artists await the user's check on the phone) |
| 14 | Settings, audio FX, light theme | 29, 31, 32, 34, 37 | ☑ 2026-12-14 (all screens, the audio effects, the light pass over every screen, tests and parity done; nothing has been listened to yet, so the equalizer, normalize, mono, crossfade and gapless checks await the user's phone) |
| 15 | Polish, performance, QA, release APK | All | ◐ computer side done 2026-12-15 (code, tests, parity sheets and the signed 1.0.0 APK); the performance, TalkBack and release-APK checks await the user's phone |

### Screen → Phase Index

| # | Screen | File | Phase |
|---|---|---|---|
| 01 | Splash | `01-splash.png` | 5 |
| 02 | Onboarding: genres | `02-onboarding-genres.png` | 5 |
| 03 | Onboarding: artists | `03-onboarding-artists.png` | 5 |
| 04 | Home | `04-home.png` | 6 |
| 05 | Search browse | `05-search-browse.png` | 7 |
| 06 | Search results | `06-search-results.png` | 7 |
| 07 | Genre page | `07-lo-fi-nights.png` | 7 |
| 08 | Your Library | `08-your-library.png` | 10 |
| 09 | Liked Songs | `09-liked-songs.png` | 10 |
| 10 | Playlist detail | `10-playlist-detail.png` | 8 |
| 11 | Album detail | `11-album-detail.png` | 8 |
| 12 | Artist profile | `12-artist-profile.png` | 8 |
| 13 | Now Playing | `13-now-playing.png` | 9 |
| 14 | Lyrics | `14-lyrics.png` | 9 |
| 15 | Queue | `15-queue.png` | 9 |
| 16 | Track options sheet | `16-track-options.png` | 9 |
| 17 | Add to playlist sheet | `17-add-to-playlist.png` | 10 |
| 18 | Create playlist dialog | `18-create-playlist.png` | 10 |
| 19 | Edit playlist | `19-edit-playlist.png` | 10 |
| 20 | Recently played | `20-recently-played.png` | 10 |
| 21 | Downloads | `21-downloads.png` | 12 |
| 22 | Profile | `22-profile.png` | 13 |
| 23 | Made for you | `23-made-for-you.png` | 6 |
| 24 | Year in Music | `24-year-in-music.png` | 13 |
| 25 | Song credits sheet | `25-song-credits.png` | 8 |
| 26 | Share sheet | `26-share.png` | 9 |
| 27 | Sleep timer sheet | `27-sleep-timer.png` | 9 |
| 28 | Output devices sheet | `28-output-devices.png` | 9 |
| 29 | Equalizer | `29-equalizer.png` | 14 |
| 30 | What's new | `30-whats-new.png` | 13 |
| 31 | Settings | `31-settings.png` | 14 |
| 32 | Playback settings | `32-playback-settings.png` | 14 |
| 33 | Audio quality & storage | `33-audio-quality-storage.png` | 12 |
| 34 | About & licenses | `34-about-licenses.png` | 14 |
| 35a | Offline state | `35-offline-error-empty-states.png` (left) | 12 |
| 35b | Empty library | `35-…` (middle) | 10 |
| 35c | No search results | `35-…` (right) | 7 |
| 36 | Lock screen + notification media | `36-android-media.png` | 4 |
| 37 | Light theme | `37-light-theme-showcase.png` | 14 |
| — | Sources & accounts (no reference image) | — | 11 |
| — | Import playlist sheet (no reference image) | — | 11 |
| — | Lyrics search sheet (no reference image) | — | 11 |

---

## 1. Global Architecture Recap

```
                 ┌──────────────────────── UI (Compose) ────────────────────────┐
                 │ Screens  ←→  ViewModels (StateFlow<UiState>, events)          │
                 │ OverlayHost (glass sheets/dialogs)   ExpandablePlayer layer   │
                 └──────────────┬───────────────────────────────┬───────────────┘
                                │                               │
                       Repositories / UseCases           PlayerController
                                │                               │ (MediaController)
       ┌────────────────────────┼────────────────────┐          │
 MusicSource: AudiusSource  JamendoSource  LocalSource      PlaybackService
       │                        │              │           (MediaSessionService + ExoPlayer
   Retrofit/OkHttp         Retrofit/OkHttp    Room          + CacheDataSource + DownloadManager)
```

- **Single Activity** (`MainActivity`), edge-to-edge, portrait-only in v1.
- **More sources (Phase 11):** `SaavnSource` and `YtMusicSource` join the `MusicSource` row above, YouTube audio is resolved by `YouTubeStreamResolver`, and Spotify (import) and Last.fm (scrobbling, recommendations) sit beside the sources as accounts, not playback sources.
- **Track identity:** `TrackKey = "<source>:<rawId>"` (for example `audius:D7KyD`, `jamendo:1532771`). It's used as the Media3 `mediaId`, the Room primary key, and the cache key.
- **Playback URIs:** use the custom scheme `lumen://<source>/track/<rawId>`, mapped to the real stream URL at play time by a `ResolvingDataSource`. Downloads and cache are keyed by `TrackKey`, so they keep working even if the stream URLs change.
- **Glass sheets and dialogs never use separate windows.** Material `ModalBottomSheet` and `Dialog` open in a new window, where Haze can't blur the app content behind them. Every sheet and dialog is drawn inside the main window by a root `OverlayHost`.
- **Now Playing is not a nav destination.** It's an expandable layer above the `NavHost` (collapsed = mini-player, expanded = full player). That makes the drag-to-expand and drag-to-dismiss stretch gestures possible.

### Navigation map

| Route (type-safe, `@Serializable`) | Screen | Opened from |
|---|---|---|
| `OnboardingGenres` | 02 | First launch |
| `OnboardingArtists` | 03 | 02 Continue |
| `Home` (tab) | 04 | Nav bar |
| `Search` (tab) | 05 / 06 | Nav bar |
| `Library` (tab) | 08 | Nav bar |
| `Profile` (tab) | 22 | Nav bar |
| `Genre(id)` | 07 | 05 tiles |
| `LikedSongs` | 09 | 08 |
| `Playlist(source, id)` | 10 | Anywhere; also used for mixes and local playlists |
| `Album(source, id)` | 11 | Anywhere |
| `Artist(source, id)` | 12 | Anywhere |
| `EditPlaylist(id)` | 19 | 10 more menu |
| `RecentlyPlayed` | 20 | 04 "Recently played ›" |
| `Downloads` | 21 | 08 "Downloaded" chip, 22 |
| `MadeForYou` | 23 | 04 "Made for you ›" |
| `YearInMusic` | 24 | 22 banner card |
| `WhatsNew` | 30 | Bell bubble in the 04 header (small addition to the reference) |
| `Settings` | 31 | 22 gear |
| `PlaybackSettings` | 32 | 31 |
| `AudioQualityStorage` | 33 | 31 (Audio quality, Storage) |
| `Equalizer` | 29 | 31, 13 more menu |
| `About` | 34 | 31 |

| Overlay (not a route) | Screen |
|---|---|
| Expanded player | 13 |
| Player pages: Lyrics / Queue | 14 / 15 |
| Glass sheets | 16, 17, 25, 26, 27, 28 |
| Glass dialog | 18 |

---

## 2. Design Tokens (taken from the reference screens)

Reference images are 1080×2400 px ≈ **411×914 dp** at 420 dpi. All tokens are in dp/sp.

### 2.1 Color

| Token | Dark | Light (37) |
|---|---|---|
| `bgBase` | `#0B0B12` | `#F4F1FA` |
| `bgDeep` | `#140F24` (indigo) | `#E9E4F7` |
| `accent` | `#8B7CFF` | `#6C5CE7` |
| `accentGlow` | `#5EE6FF` | `#2FB8D8` |
| `accentGradient` | `#9A8CFF → #6A5AE0` | same |
| `progressGradient` | `#8B7CFF → #5EE6FF` | same |
| `textPrimary` | `#FFFFFF` | `#17132B` |
| `textSecondary` | white 70% | `#17132B` 68% |
| `textTertiary` | white 45% | `#17132B` 45% |
| `glassTint` | black 35–55% | white 45–65% |
| `glassBorder` | white 18% | white 70% |
| `glassHighlight` | white 30% → 0% (top edge) | white 90% → 0% |
| `eyebrow` | `#B9B0FF` | `#6C5CE7` |
| `danger` | `#FF6B8B` | `#E0446A` |

### 2.2 Shape

| Token | Value | Used by |
|---|---|---|
| `radiusXs` | 12 dp | Track artwork in rows |
| `radiusSm` | 16 dp | Shortcut cards (04) |
| `radiusMd` | 22 dp | List row cards (08), setting groups |
| `radiusLg` | 24 dp | Mix cards, stat cards, mini-player |
| `radiusXl` | 32 dp | Sheets, player artwork container |
| `pill` | 50% | Chips, nav bar, buttons |
| `circle` | 50% | Play bubbles, avatars |

### 2.3 Spacing and sizes

| Token | Value |
|---|---|
| Screen horizontal padding | 20 dp |
| Section gap | 24 dp |
| Row gap (glass list) | 10 dp |
| Chip height | 36 dp |
| Shortcut card height | 48 dp (2 columns, 8 dp gap) |
| List row card height | 72 dp, art 52 dp |
| Mini-player height | 64 dp, 12 dp above the nav bar |
| Nav bar | 68 dp tall, pill, 16 dp side margin, 12 dp bottom margin + gesture inset |
| Nav selected bubble | 88×56 dp accent glass |
| Play bubble | 56 dp (rows/headers), 64 dp (artist hero), 88 dp (Now Playing) |
| Progress track | 4 dp idle, 10 dp while dragging |
| Sheet handle | 36×4 dp |
| Big title | 34 sp Bold |
| Section title | 22 sp SemiBold |
| Row title | 17 sp SemiBold |
| Body | 15 sp |
| Caption | 12–13 sp |
| Eyebrow | 12 sp Medium, uppercase, +0.15 em letter spacing |

### 2.4 Typography
- The app uses **Poppins** (it replaced Lato on 2026-12-10 at the user's request), which is free under the OFL. The Regular, Medium, SemiBold, Bold and Black weights are bundled in `res/font/` (no Google Play Services dependency).
- Swap the whole family in one place (`LumenTypography`) if you change your mind.

### 2.5 Glass recipe

| Layer | Implementation |
|---|---|
| Backdrop blur | Haze `hazeEffect` with blur radius `glassBlur` (default 32 dp; Settings 31 "Glass intensity" maps 0–100% to 8–48 dp) |
| Tint | Haze `HazeTint` with `glassTint` (alpha scaled by intensity) |
| Noise | Haze `noiseFactor ≈ 0.06` (stops gradient banding) |
| Border | 1 dp `Brush.verticalGradient(white 28% → white 8%)` |
| Specular sheen | `drawWithContent`: a radial gradient (white 18% → 0) at the top-left |
| Shadow | A soft 24 dp ambient shadow, accent-tinted at 12% (dark) or black 8% (light) |
| Fallback API < 31 | No blur: the tint is raised by 20% alpha, and border and sheen are kept |

---

## 3. Bubbly Stretch Motion Spec (ColorOS-style)

The goal: everything feels like **soft liquid glass**. It squishes when pressed, stretches when pulled, wobbles slightly when released, and settles with a little bounce. Every effect is built once in Phase 2 and reused everywhere.

### 3.1 Spring tokens

```kotlin
object LumenSprings {
    fun <T> bubble() = spring<T>(dampingRatio = 0.45f, stiffness = 380f)
    fun <T> stretch() = spring<T>(dampingRatio = 0.55f, stiffness = 260f)
    fun <T> morph() = spring<T>(dampingRatio = 0.7f, stiffness = 200f)
    fun <T> settle() = spring<T>(dampingRatio = 0.82f, stiffness = 500f)
    fun <T> snappy() = spring<T>(dampingRatio = 0.9f, stiffness = 1200f)
}
```

**Reduce motion:** if the system animator scale is 0, or the in-app "Reduce motion" setting is on, every token falls back to `snappy()` and the decorative loops (orbs, glow pulses) stop.

### 3.2 Effect catalog

| # | Effect | Behavior | Where |
|---|---|---|---|
| M1 | **Bubble press** | On press: scaleX 0.96, scaleY 0.92 (squash). On release: spring back past 1.0 (≈1.03) and settle (`bubble`). Light haptic tick. | All buttons, chips, cards, rows, nav items |
| M2 | **Elastic stretch overscroll** | Pulling past a scroll edge moves the content with rubber-band damping, **and** stretches it (scaleY up to 1.06, pivot at the pulled edge). Release springs back with a small bounce (`stretch`). Applied app-wide through `LocalOverscrollFactory`. | Every scrolling list and grid |
| M3 | **Liquid tab indicator** | The selected bubble moves between tabs like a water drop. The edge in the direction of travel uses a fast spring (stiffness 900), the other edge a slow one (280), so it stretches long and then contracts. | Nav bar, tab pills (06), segmented pills (12, 31, 33) |
| M4 | **Jelly slider** | While dragging, the track grows from 4 to 10 dp and the thumb from 14 to 22 dp. The thumb stretches with drag speed (`scaleX = 1 + clamp(|v|/4000, 0, 0.25)`, scaleY inverse). On release, it settles with overshoot. Haptic ticks at each step. | Seek bars (13, 36-style), volume (28), glass intensity (31), crossfade (32), EQ (29) |
| M5 | **Chip pop** | When toggled: scale 1 → 1.10 → 1 (`bubble`), the fill floods from the tap point (radial reveal), and the ✓ icon scales in. | 02, filters (04, 08), presets (29) |
| M6 | **Stretchy sheet** | Sheets open with spring overshoot. Dragging above full height stretches them (scaleY ≤ 1.04, pivot bottom); dragging down rubber-bands. On dismiss, the dim and blur fade together. | All sheets |
| M7 | **Player morph** | Mini-player → full player: the artwork, title and play bubble move as shared elements on `morph`. The container's corner radius goes from 24 to 0 dp, and the background blur and tint cross-fade. Dragging down moves the player with the finger, and it squashes slightly (scaleX 0.97). | 13 ↔ mini-player |
| M8 | **Play bubble breathe** | The play/pause icon morphs between shapes. While music plays, a soft outer glow pulses at about 0.6 Hz (alpha 0.25 ↔ 0.45). On press, M1 applies with a deeper squash (0.88). | Play buttons |
| M9 | **Like burst** | The heart scales 0 → 1.25 → 1, and 6–8 small glass bubbles burst outward and fade (300 ms). Medium haptic. | Like buttons |
| M10 | **Staggered bubble-in** | On first appearance, items scale 0.92 → 1 and fade in, 28 ms apart (max 10 items). Not replayed on recomposition. | Lists, grids, carousels |
| M11 | **Floating orbs** | 3–5 blurred radial orbs drift slowly (20–40 s loops) behind the glass and pick up colors from the current artwork. Paused when the app isn't visible. | Every screen background |
| M12 | **Stretchy pull-to-refresh** | A glass orb stretches into a teardrop as you pull, then pops into a spinner. | Home, What's new, Downloads |
| M13 | **Drag-reorder lift** | A lifted row scales to 1.04, gets a deeper shadow, and the rows around it move aside on `stretch`. | Queue (15), Edit playlist (19) |
| M14 | **Dial spring** | Rotary knobs and the timer dial rotate with spring overshoot and tick haptics. | 27, 29 |

### 3.3 Core algorithms

Rubber-band distance (used by M2, M6, M7):
```kotlin
fun rubberBand(offset: Float, dimension: Float, coefficient: Float = 0.55f): Float =
    (1f - 1f / (abs(offset) * coefficient / dimension + 1f)) * dimension * sign(offset)
```

Stretch scale from rubber-band distance:
```kotlin
fun stretchScale(distance: Float, dimension: Float, maxStretch: Float = 0.06f): Float =
    1f + (abs(distance) / dimension).coerceIn(0f, 1f) * maxStretch
```

Implement M1 as a `Modifier.Node` (`BubblyPressNode`), not with `composed {}`, so it stays fast in long lists.

### 3.4 Haptics map

| Action | Constant |
|---|---|
| Button / chip press | `HapticFeedbackConstants.CLOCK_TICK` |
| Toggle on, like, add | `CONFIRM` (API 30+, fallback `VIRTUAL_KEY`) |
| Slider step / dial tick | `SEGMENT_FREQUENT_TICK` (API 34+, fallback `CLOCK_TICK`) |
| Overscroll limit reached | `GESTURE_THRESHOLD_ACTIVATE` (API 34+) |
| Error | `REJECT` (API 30+) |

---

## 4. Testing Strategy (applies to all phases)

### 4.1 Test stack

| Layer | Tools | Location |
|---|---|---|
| Unit (pure Kotlin, ViewModels, mappers, algorithms) | JUnit 4, kotlinx-coroutines-test, Turbine, MockK, Truth | `app/src/test` |
| API contract | OkHttp `MockWebServer` + JSON fixtures in `src/test/resources/api/` | `app/src/test` |
| Database | Room in-memory DB, Robolectric | `app/src/test` |
| Compose UI | `createAndroidComposeRule`, Hilt test runner, fake repositories | `app/src/androidTest` |
| Screenshot | Roborazzi (Robolectric) at `w411dp-h914dp-420dpi` | `app/src/test/screenshots` |
| Playback | Media3 `test-utils` / `test-utils-robolectric` (`TestExoPlayerBuilder`, `TestPlayerRunHelper`) | `app/src/test` |
| Performance | Macrobenchmark (startup, scroll jank) + Baseline Profile | `:benchmark`, `:baselineprofile` modules |
| Leaks | LeakCanary (debug only) | — |
| Static analysis | Android Lint, detekt, ktlint | CI and pre-commit |

### 4.2 Fixture mode
- A debug-only **Fixture mode** (toggled from the component gallery) replaces both music sources with `FixtureMusicSource`. It serves the exact content from the references: "Apricot Receiver" by Iona Veyl, "Afterglow Index", "Low Sun Club", "Dune Register", "Hollow Prism", Maro Venn, Senn Tavi, Mica Oru, Moth Vale, Orris Fern, and so on.
- Fixture artwork lives in `app/src/debug/res/drawable-nodpi/` (cropped from the reference images, debug builds only).
- Screenshot tests and the visual parity check (§4.4) both use Fixture mode.

### 4.3 Test naming
`<Unit>Test.kt` → `fun given_<state>_when_<action>_then_<result>()`. Every screen gets at least:
1. A ViewModel unit test (loading → success / empty / error states)
2. A Compose UI test (key interactions)
3. A Roborazzi screenshot (dark; plus light for 04, 08, 13)

### 4.4 Visual parity check (per screen)
1. Run the debug build in Fixture mode on your phone. If its screen isn't 1080×2400, compare proportions and spacing rather than exact pixels; Roborazzi screenshots at `w411dp-h914dp-420dpi` give the exact-size comparison.
2. `adb exec-out screencap -p > /tmp/<NN>-actual.png`
3. `convert reference-screens/<NN>-*.png /tmp/<NN>-actual.png +append /tmp/<NN>-compare.png`
4. Check: layout, spacing, radii, colors, glass blur, typography and hierarchy. Small content differences are fine; structural differences are not.

### 4.5 Device matrix

| Device | Purpose |
|---|---|
| Physical phone, Android 12+ (ideally ColorOS / OxygenOS) | Real blur, motion feel, audio, Bluetooth |
| Robolectric screenshots, `sdk = 30` | No-blur fallback (no emulator needed) |
| Robolectric screenshots, `sdk = 26` | minSdk smoke test |
| Robolectric screenshots, `w360dp-h640dp` | Overflow and clipping on small screens |
| Phone with *Display size* set to largest | Real-device check for small-screen layouts |
| Font scale 200% + TalkBack | Accessibility |

### 4.6 Running tests
```bash
./gradlew testDebugUnitTest
./gradlew recordRoborazziDebug
./gradlew verifyRoborazziDebug
./gradlew connectedDebugAndroidTest
./gradlew :benchmark:connectedBenchmarkReleaseAndroidTest
./gradlew :app:generateBaselineProfile
./gradlew lint detekt ktlintCheck
```

---

## Phase 0 — Prerequisites & Decisions

**Goal:** Everything you need is installed, and the remaining open decisions are locked.

### Tasks
1. **Install (command line only, no Android Studio):**
   - JDK 21 (already installed).
   - Android SDK core in `~/Android/Sdk`: platform-tools, a platform for the latest stable API, build-tools and accepted licenses. Optionally add the SDK command-line tools (`sdkmanager`) to install or update components.
   - ImageMagick, already installed, for parity checks.
2. **Physical device (the only test device; there is no emulator):** enable Developer options → USB debugging (and on ColorOS, also *Install via USB*) → check `adb devices`.
3. **Jamendo key:** create a free app at https://devportal.jamendo.com and copy the `client_id`.
4. **Lock these decisions** (record them in `PROJECT.md` §2):

| Decision | Proposed default |
|---|---|
| App name | **Lumen** (already used in all the references) |
| Package name | `com.lumen.music` (any reverse-domain name you own or prefer) |
| Font | **Poppins** (was Lato until 2026-12-10) |
| Orientation | Portrait only (v1) |
| Default theme | Dark |
| Version control | `git init` with a `.gitignore` for Android |

### DoD
- [x] `adb devices` lists your phone (OnePlus CPH2707, Android 16)
- [x] Jamendo `client_id` obtained (verified, stored in `local.properties`)
- [x] Decisions written into `PROJECT.md` (D9–D13)

---

## Phase 1 — Project Scaffold & Tooling

**Goal:** An empty but fully wired project that builds, runs, and runs tests and lint.

### Tasks
1. Scaffold the project by hand from the command line (Android Studio is not installed): an `app/` module and the Gradle wrapper (9.9.3).
2. **Gradle setup:**
   - Kotlin DSL, version catalog `gradle/libs.versions.toml`, Kotlin 2.x with the Compose compiler plugin, KSP.
   - `minSdk 26`, `targetSdk 37`, `compileSdk` 37.2 (`release(37) { minorApiLevel = 2 }`; Compose BOM 2026.12 needs 37.1 or later), `jvmToolchain(17)`.
3. **Dependencies (catalog aliases):**

| Group | Libraries |
|---|---|
| Compose | `compose-bom`, `ui`, `foundation`, `animation`, `material3`, `ui-tooling(-preview)`, `material-icons-extended` (or a custom icon set, see Phase 2) |
| AndroidX | `core-ktx`, `activity-compose`, `lifecycle-runtime-compose`, `lifecycle-viewmodel-compose`, `core-splashscreen`, `palette-ktx`, `work-runtime-ktx`, `datastore-preferences`, `paging-runtime`, `paging-compose`, `mediarouter` |
| Navigation | `navigation-compose` (type-safe routes) |
| DI | `hilt-android`, `hilt-compiler` (KSP), `hilt-navigation-compose`, `hilt-work` |
| Network | `retrofit`, `converter-kotlinx-serialization`, `okhttp`, `logging-interceptor`, `kotlinx-serialization-json` |
| Images | `coil-compose` (Coil 3), `coil-network-okhttp` |
| Database | `room-runtime`, `room-ktx`, `room-paging`, `room-compiler` (KSP) |
| Media | `media3-exoplayer`, `media3-session`, `media3-datasource-okhttp`, `media3-ui-compose` (optional) |
| Glass | `dev.chrisbanes.haze:haze`, `haze-blur`, `haze-blur-materials`, `haze-glass` (Haze 2.x split `haze-materials` into these) |
| Lists | `sh.calvin.reorderable:reorderable` (drag reorder) |
| Licenses | `com.mikepenz:aboutlibraries-compose` + Gradle plugin |
| Debug | `leakcanary-android` |
| Test | `junit`, `kotlinx-coroutines-test`, `turbine`, `mockk`, `truth`, `mockwebserver`, `room-testing`, `robolectric`, `roborazzi`, `roborazzi-compose`, `media3-test-utils(-robolectric)`, `hilt-android-testing`, `androidx-test-runner/rules/ext-junit`, `compose-ui-test-junit4`, `compose-ui-test-manifest` |
| Benchmark | `benchmark-macro-junit4`, `profileinstaller`, `baselineprofile` plugin |

4. **Secrets:** add `JAMENDO_CLIENT_ID` and `AUDIUS_APP_NAME=Lumen` to `local.properties`, read them into `BuildConfig` fields, and keep `local.properties` in `.gitignore`.
5. **Build types:**
   - `debug`: `applicationIdSuffix ".debug"`, Fixture mode available, logging interceptor at BODY level.
   - `release`: R8 + `shrinkResources`, ProGuard rules for kotlinx.serialization, Retrofit and Media3.
6. **Hilt:** `LumenApp : Application` with `@HiltAndroidApp`, `MainActivity` with `@AndroidEntryPoint`, `enableEdgeToEdge()`, and `screenOrientation="portrait"`.
7. **Package skeleton** (empty packages; see `PROJECT.md` §5): `core/designsystem`, `core/motion`, `core/ui`, `data/source/audius`, `data/source/jamendo`, `data/source/fixture`, `data/local`, `data/repository`, `domain/model`, `domain/usecase`, `playback`, `feature/*`, `di`.
8. **Static analysis:** detekt + ktlint Gradle plugins, plus a detekt rule that blocks comments if you want the codebase comment-free.
9. **Modules:** add `:benchmark` (Macrobenchmark) and `:baselineprofile`, both targeting `:app`.
10. **Optional CI:** a GitHub Actions workflow running `assembleDebug testDebugUnitTest lint detekt`.

### Tests
- A sample unit test and a sample Compose UI test (just enough to prove the setup works).

### DoD
- [x] `./gradlew assembleDebug` succeeds, and the app installs and shows an empty screen edge-to-edge (build and Robolectric render verified; on-device check deferred to the user's manual testing)
- [x] `./gradlew testDebugUnitTest lint detekt ktlintCheck` pass
- [x] `BuildConfig.JAMENDO_CLIENT_ID` is readable at runtime (`BuildConfigTest` passes; `MainActivityTest` checks it on the device during the user's manual testing)
- [x] `assembleRelease` builds (with a debug signing config for now)

### Outcome (2026-12-09)
- **Toolchain.** The machine has only a Java 21 *runtime* (no `javac`). The foojay resolver in `settings.gradle.kts` downloads a JDK 17 into `~/.gradle/jdks` for compilation, so there is no system change. Every `JavaCompile` task, including Hilt's, is pinned to that JDK in the root build. Unit tests run on Java 21, because Robolectric's SDK 36 sandbox requires it.
- **Pinned versions.** AGP 9.5.3 (built-in Kotlin), Kotlin 2.4.21, KSP 2.3.15, Hilt 2.61, Compose BOM 2026.12.00, Media3 1.11.1, Room 2.8.5, Haze 2.2.0, Coil 3.6.3, Robolectric 4.18.1 (`sdk=36`), Roborazzi 1.81.0, detekt 2.0.0-alpha.7, ktlint 1.8.0. Kotlin stays on 2.4.x to match detekt 2.0's compiler, and Coil stays on 3.6.x because 3.7 is built with Kotlin 2.5.
- **Comment ban.** The `:detekt-rules` module provides the `lumen:NoComments` rule (it flags line, block and KDoc comments), and every module runs it through `detektPlugins`.
- **Tests.** `BuildConfigTest` (unit), `LumenRootTest` (Robolectric Compose test plus the Roborazzi baseline in `app/src/test/screenshots/`), `NoCommentsTest` (5 cases), and `MainActivityTest` (Hilt instrumented test on the phone, which also checks `BuildConfig` at runtime).
- **Known warning.** The AboutLibraries plugin resolves `debugCompileClasspath` while it configures. This is a performance warning from the plugin and does not fail the build.
- **CI.** `.github/workflows/ci.yml` reads `JAMENDO_CLIENT_ID` from a repository secret. The repository has no remote yet.

---

## Phase 2 — Design System + Bubbly Motion Engine

**Goal:** Every visual building block and every motion effect from §2–§3, viewable in a debug **Component Gallery** screen. No real data yet.

### Tasks

**2.1 Theme (`core/designsystem/theme`)**
- `LumenColors` (dark and light from §2.1), `LumenTypography` (Poppins, §2.3), `LumenShapes` (§2.2), `LumenDimens` (§2.3).
- `LumenTheme(themeMode, glassIntensity, dynamicColor)` provides `CompositionLocal`s: `LocalLumenColors`, `LocalGlassStyle`, `LocalHazeState`, `LocalArtworkPalette`, `LocalReduceMotion`.
- Map Material 3 `colorScheme` onto Lumen colors, so stock M3 parts (text fields, cursors) fit in.

**2.2 Backdrop (`core/designsystem/backdrop`)**
- `LumenBackdrop`: the root background with a mesh gradient (`bgBase`, `bgDeep`, and 3 colored blobs) plus floating orbs (M11), drawn in a single `Canvas`. It's marked `hazeSource(LocalHazeState)`.
- `ArtworkPalette`: extracts vibrant, dark-vibrant, muted and light-vibrant colors from a Coil bitmap with AndroidX Palette, and caches them per artwork URL in an LRU cache.
- Backdrop colors animate to the new palette over 700 ms (tween) when the playing track or the screen's hero art changes. If "Dynamic color" is off, a fixed violet palette is used.

**2.3 Glass primitives (`core/designsystem/glass`)**

| Component | Notes |
|---|---|
| `GlassSurface(shape, tone, content)` | Base: Haze effect, tint, border, sheen, shadow. `tone` = `Regular` / `Thick` / `Thin` / `Accent` |
| `GlassCard` | `GlassSurface` + M1 press + optional click |
| `GlassRow` | 72 dp list card: artwork, title, subtitle, trailing slot (08, 20, 21) |
| `GlassChip` | 36 dp pill: selected = accent gradient glass + ✓ (M5) |
| `GlassIconButton` | 44 dp circle (back, more, search, settings) |
| `BubbleButton` | Primary pill button, accent gradient glass, convex highlight (02 Continue, 03 Done) |
| `PlayBubble(size, isPlaying)` | M8 + M1, glossy radial gradient |
| `GlassTextField` | Search bubble (05) and dialog fields (18) |
| `GlassSwitch` | Bubbly switch with thumb squash (32) |
| `JellySlider` | M4 (31, 32, 28) |
| `SeekBar` | M4 with time labels (13) |
| `SegmentedPills` | M3 liquid selection (06, 12, 31, 33) |
| `GlassSectionHeader(title, onMore)` | "Made for you ›" |
| `EyebrowText` | Uppercase accent label |
| `ArtworkImage` | Coil + rounded + placeholder gradient + crossfade |
| `CircleAvatar` | With an optional glow ring (03, 22) |
| `SourceBadge(source)` | Tiny "A"/"J" pill (06) |
| `GlassNavBar` | Floating pill, 4 tabs, M3 indicator |
| `GlassTopBar` | Collapsing title, which blurs in on scroll (09, 10, 11, 12) |
| `GlassSheet` | M6, drawn inside the app window, inside `OverlayHost` |
| `GlassDialog` | Centered glass card + dim (18) |
| `GlassSnackbar` | "Added to queue" toast bubble |
| `EmptyState(icon, title, body, action)` | 35a/b/c orb illustrations |
| `ShimmerGlass` | Glass skeleton loader |

**2.4 Motion (`core/motion`)**
- `LumenSprings` (§3.1), `rubberBand` and `stretchScale` (§3.3).
- `BubblyPressNode` + `Modifier.bubblyPress()` (M1).
- `ElasticOverscrollEffect` + `LumenOverscrollFactory` provided in `LumenTheme` (M2).
- `LiquidIndicator` (M3), `JellyThumb` (M4), `ChipPop` (M5), `Modifier.staggeredBubbleIn(index)` (M10), `LikeBurst` (M9), `StretchyPullRefresh` (M12), `HapticsHelper` (§3.4).
- `LocalReduceMotion`: reads `Settings.Global.ANIMATOR_DURATION_SCALE` and the in-app setting.

**2.5 Overlay host (`core/ui/overlay`)**
- `OverlayHost` sits at the root, above the `NavHost` and the player layer. It exposes `LocalOverlayController` with `showSheet { }`, `showDialog { }`, `dismiss()`.
- It handles back presses (`BackHandler`), the dim scrim plus extra backdrop blur, and focus, and lets several overlays stack.

**2.6 Icons and brand assets**
- One rounded line-icon style (1.75 px stroke): either Material Symbols Rounded (outlined at weight 300) or a custom set of `ImageVector`s. Filled versions are used for active states.
- Logo: **concept B, Light ribbon** (PROJECT.md D8). Use the assets from `brand/`:
  - Adaptive icon: `04-adaptive-foreground.png` + `05-adaptive-background.png` → `mipmap-anydpi-v26/ic_launcher.xml` (export each density from the 432 px masters); monochrome `06-monochrome-icon.png` → `<monochrome>` layer (convert to a vector drawable if possible).
  - Notification small icon: `07-notification-icon.png` → convert to a white vector drawable `ic_stat_lumen`.
  - Android 12+ splash: `08-splash-icon.png` → `windowSplashScreenAnimatedIcon`, background `#0B0B12`.
  - In-app orb (splash overlay 01, About 34, wordmark header): `01-mark-glass.png` as WebP in `drawable-nodpi`.
  - Wordmark and lockups: `10-wordmark-white.svg`, `11-wordmark-ink.svg`, `14-lockup-horizontal-white.svg` → vector drawables (Android Studio *Vector Asset* import).
  - Play Store / about image: `03-play-store-icon.png`.
  - In light theme, the header and About wordmark switch to `11-wordmark-ink.svg`; the glass wordmark is used only on dark or colorful backgrounds.

**2.7 Component Gallery (debug only)**
- A `GalleryActivity` (debug source set) showing every component in dark and light, a reduce-motion toggle, a glass intensity slider, and the Fixture mode toggle.

### Tests
- Unit: `rubberBand` (monotonic, bounded by `dimension`, symmetric), `stretchScale` (clamped), palette mapping (fallback when the bitmap has too few colors).
- Compose UI: `GlassChip` toggles its selected state and semantics; `JellySlider` changes value on drag and supports accessibility actions (`setProgress`); `GlassSheet` dismisses on back and on drag down.
- Roborazzi: a gallery screenshot for each component in dark and light, and in fallback mode (`sdk = 30`).
- Manual, on a real device: feel every M-effect, confirm 120 Hz smoothness (Profile GPU rendering bars under the line), and check the blur on API 31+ and the fallback on API 30.

### DoD
- [x] Every component in §2.3 is in the gallery, in both themes (25 component sections, each with a dark and a light Roborazzi baseline)
- [x] All M1–M14 effects can be shown in the gallery (M7 gets a placeholder demo; the real one comes in Phase 9)
- [x] Overscroll stretch works on every `LazyColumn`/`LazyRow` without per-screen code (`LumenThemeTest` pulls a plain `LazyColumn` and checks the stretch and the settle)
- [x] Reduce motion turns off the decorative motion
- [x] Tests green; screenshots recorded (the on-device feel, 120 Hz and real-blur check is deferred to the user's manual testing)

### Outcome (2026-12-09)
- **Where things live.** `core/designsystem/{theme,backdrop,glass,component,icon}`, `core/motion`, `core/ui/overlay`. The gallery is in `app/src/debug/java/com/lumen/music/gallery` and has its own launcher entry, "Lumen Gallery", in debug builds only. The release APK contains no gallery code.
- **Glass.** `GlassSurface` uses Haze 2.2 `hazeBlur` over `LocalHazeState`. Without a haze state, or on API 30 and below, it uses a tint that is 20% more opaque. `GlassStyle.tintFor` scales the tint with the intensity setting, and the light theme frosts harder.
- **Haze layering.** The backdrop is the main haze source. `OverlayHost` wraps the screen content in a second haze source and gives overlays that state, so sheets and dialogs blur the real screen behind them, not just the backdrop.
- **Motion.** M1 is an `IndicationNodeFactory` (`BubblyIndication`), so it works with any `clickable`, `toggleable` or `selectable`. M2 is a custom `OverscrollEffect` provided through `LocalOverscrollFactory`; under reduce motion the stretch is off and only the rubber-band translation stays. `LumenMotion` replaces every spring token with `snappy` under reduce motion. The orb drift (M11), the play-bubble glow (M8) and the M10 stagger also stop.
- **Overlays.** `OverlayController` has `showSheet`, `showDialog`, `dismiss`, `dismiss(id)`, `dismissAll` and `showToast`. Overlays stack, only the top one handles back, and each sheet waits for its own close animation before it is removed.
- **Assets.**
  - Poppins TTFs are in `res/font`, with the license in `assets/licenses`.
  - 77 Material Symbols Rounded icons (weight 300; 11 of them filled) are vector drawables, exposed through `LumenIcons`.
  - From `brand/`: adaptive launcher icon with a monochrome layer, `ic_stat_lumen`, Android 12+ splash (`Theme.Lumen.Starting` + `installSplashScreen()`), the in-app orb (WebP), and the wordmark and lockup vectors.
- **Developer settings.** `DeveloperSettings` (a Hilt singleton) stores the Fixture mode flag that the gallery toggles. It is ignored in builds where `FIXTURE_MODE_AVAILABLE` is false.
- **Tests.** 154 app tests and 94 Roborazzi baselines:
  - Unit: rubber band, slider math, glass style, motion tokens, overlay controller, duration formatting, palette fallback.
  - Robolectric Compose: chip, slider, sheet and dialog dismissal, theme and overscroll.
  - Screenshots: 39 sections plus 3 overlays, in dark and light; 9 sections on `sdk = 30`; the root.
- **Config changes.** detekt now accepts `SCREAMING_CASE` constants, uses 140 columns like ktlint, ignores token enums in `MagicNumber`, allows 3 returns, and excludes `debug`/`testDebug` from `MagicNumber`.

---

## Phase 3 — Data Layer

**Goal:** Reliable, cached, testable access to Audius, Jamendo and local data behind `MusicSource` and repositories.

### 3.0 API verification spike (first half-day)
Confirm against the live docs, record the results in `PROJECT.md` §3, and save sample responses as test fixtures:
- **Audius:**
  - How to choose a host (discovery list vs. a single gateway) and whether `app_name` and/or an API key is required.
  - Rate limits.
  - Endpoints: trending (with `genre`, `time`), underground trending, track search, user search, playlist search, user tracks, user albums, related artists, playlist tracks, the stream redirect, and artwork sizes.
- **Jamendo:**
  - Request quota.
  - The `tracks`, `artists`, `albums`, `playlists`, `artists/tracks` and `albums/tracks` endpoints.
  - Supported `audioformat` values (`mp31`, `mp32`, `ogg`, `flac`), `include` (`musicinfo`, `licenses`, `lyrics`, `stats`), `order` (`popularity_week`, `releasedate_desc`), `tags`/`fuzzytags`, and `imagesize`.
- **LRCLIB** (optional lyrics source, `https://lrclib.net/api/get?track_name=&artist_name=&duration=`): check its availability and terms.

### 3.1 Domain models (`domain/model`)
```kotlin
enum class SourceId { AUDIUS, JAMENDO, LOCAL, FIXTURE }
@JvmInline value class TrackKey(val value: String)
data class Artwork(val small: String?, val medium: String?, val large: String?)
data class ArtistRef(val key: String, val name: String)
data class AlbumRef(val key: String, val title: String)
data class Track(
    val key: TrackKey,
    val source: SourceId,
    val title: String,
    val artist: ArtistRef,
    val album: AlbumRef?,
    val durationMs: Long,
    val artwork: Artwork,
    val genre: String?,
    val playCount: Long?,
    val license: License?,
    val shareUrl: String?,
)
data class Artist(val key: String, val source: SourceId, val name: String, val avatar: Artwork, val cover: Artwork?, val followers: Long?, val bio: String?)
data class Album(val key: String, val source: SourceId, val title: String, val artist: ArtistRef, val artwork: Artwork, val releaseDate: LocalDate?, val tracks: List<Track>)
data class Playlist(val key: String, val source: SourceId, val title: String, val owner: String?, val artwork: Artwork, val description: String?, val tracks: List<Track>)
data class License(val name: String, val url: String?)
data class Lyrics(val lines: List<LyricLine>, val synced: Boolean)
data class LyricLine(val timeMs: Long?, val text: String)
data class Genre(val id: String, val title: String, val audiusGenre: String?, val jamendoTags: List<String>, val artRes: Int)
```

### 3.2 `MusicSource` interface
Extend the one in `PROJECT.md` §5 with `trendingByGenre`, `newReleases`, `searchArtists`, `searchAlbums`, `searchPlaylists`, `artistAlbums`, `artistSingles`, `relatedArtists`, `album`, `lyrics(track)`, and `streamUri(track, quality)`. Unsupported calls return empty lists; they don't throw.

### 3.3 Remote implementations
- **Audius:**
  - `AudiusHostProvider` chooses a healthy host, caches it in DataStore for 24 h, and fails over on errors.
  - An `AudiusInterceptor` adds `app_name` to every request.
  - `AudiusApi` (Retrofit), DTOs (`@Serializable`), and `AudiusMapper` → domain.
- **Jamendo:**
  - A `JamendoInterceptor` adds `client_id` and `format=json`.
  - `JamendoApi`, DTOs, and `JamendoMapper` (`license_ccurl` → `License`; `shareurl`; `musicinfo.tags.genres` → genre).
- **Fixture:** `FixtureMusicSource` (debug) with the reference content (§4.2).
- **OkHttp:**
  - 20 MB HTTP disk cache.
  - Timeouts: 10 s connect, 20 s read.
  - Retry with exponential backoff (max 2) for GET requests that fail with 5xx or IOException.

### 3.4 Repositories and use cases
| Class | Responsibility |
|---|---|
| `CatalogRepository` | Merges sources: Audius first, then Jamendo, with dedup by normalized title + artist. Calls run in parallel with `async`; if one source fails, results from the other are still returned |
| `SearchRepository` | Paging 3 `PagingSource` per tab and per source, interleaved |
| `LibraryRepository` | Likes, local playlists, follows, hidden songs |
| `HistoryRepository` | Play events, recently played, stats |
| `LyricsRepository` | Jamendo lyrics → LRCLIB → none |
| `MixRepository` | Builds and caches daily mixes (Phase 6) |
| `GenreCatalog` | Static list of 12 genres matching 02 and 05, with Audius genre names and Jamendo tags |

### 3.5 Room (`data/local`), `LumenDatabase` v1

| Entity | Key fields |
|---|---|
| `TrackEntity` | `key` PK, snapshot of all track fields (so the library works offline) |
| `LikedTrackEntity` | `trackKey` PK, `likedAt` |
| `PlaylistEntity` | `id` PK (UUID), `title`, `description`, `coverUri`, `createdAt`, `updatedAt`, `pinned` |
| `PlaylistTrackEntity` | `playlistId`, `trackKey`, `position` (composite PK `playlistId+position`) |
| `FollowedArtistEntity` | `artistKey` PK, name, avatar, `followedAt` |
| `PlayEventEntity` | `id`, `trackKey`, `startedAt`, `listenedMs`, `completed`, `contextType`, `contextKey` |
| `SearchHistoryEntity` | `query` PK, `searchedAt` |
| `HiddenTrackEntity` | `trackKey` PK |
| `DownloadMetaEntity` | `trackKey` PK, `requestedAt`, `quality` |
| `NotificationEntity` | `id`, `type`, `title`, `body`, `artKey`, `targetRoute`, `createdAt`, `read` |
| `MixCacheEntity` | `mixId`, `date`, `trackKeysJson` |

- Add a schema export folder, with migration tests from v2 onward.

### 3.6 DataStore (`UserPreferences`)
`onboardingDone`, `selectedGenres`, `selectedArtistKeys`, `profileName`, `profileAvatarUri`, `themeMode`, `glassIntensity`, `dynamicColor`, `reduceMotion`, `crossfadeEnabled`, `crossfadeSeconds`, `gapless`, `normalizeVolume`, `autoplaySimilar`, `showLyrics`, `monoAudio`, `streamQuality`, `downloadQuality`, `cacheLimitMb`, `eqEnabled`, `eqPreset`, `eqBands`, `bassDb`, `trebleDb`, `notifyNewReleases`.

### 3.7 Connectivity
`ConnectivityObserver` (a `NetworkCallback` → `StateFlow<Boolean>`), used by repositories (offline → serve only Room and downloaded data) and by the UI (35a).

### Tests
- MockWebServer contract tests for every Audius and Jamendo endpoint using the saved fixtures (parsing, mapping, missing optional fields).
- `AudiusHostProvider` failover test.
- `CatalogRepository`: merge order, dedup, partial failure.
- Room DAO tests: playlist reorder, like/unlike, play-event aggregation queries.
- Paging tests (`androidx.paging:paging-testing`).

### DoD
- [x] A debug screen or log shows real trending tracks from both sources (the debug "Lumen Data" screen and the `LumenData` Logcat tag; `LiveApiSmokeTest` fetched real trending from both sources through the same classes on 2026-12-10; the on-device look is left for the user's manual testing)
- [x] All endpoints covered by contract tests (MockWebServer + saved fixtures for every Audius, Jamendo and LRCLIB call)
- [x] Offline mode serves cached library data without crashing (`CatalogRepositoryTest`, `InterleavedPagingSourceTest`, `LyricsRepositoryTest`; library flows read only Room)
- [x] `PROJECT.md` §3 updated with the verified API facts

### Outcome (2026-12-10)
- **Spike results** (details in `PROJECT.md` §3):
  - Audius needs no key: `app_name` is enough, and an optional API key gives 10 requests/second. Host discovery currently returns one gateway, `https://api.audius.co`.
  - Audius has no album search: album search uses `/v1/search/autocomplete`. `/v1/tracks/recent` does not exist, so new releases are built from weekly trending.
  - Lumen's Cinematic genre maps to the Audius genre `Soundtrack`.
  - Jamendo reports errors inside an HTTP 200 response. Numbers in nested track lists are strings. Lyrics are plain text.
  - LRCLIB needs an identifying `User-Agent`.
  - Fixtures live in `app/src/test/resources/api/{audius,jamendo,lrclib}`. The LRCLIB lyrics text is invented, so no copyrighted lyrics are committed. The Jamendo `client_id` and personal emails are scrubbed.
- **Where things live:**
  - `domain/model`: `Track`, `Artist`, `Album`, `Playlist`, `Lyrics`, `Genre`, `TrackKey`/`ContentKey`, `AudioQuality`, library and stat types, `CatalogResult`.
  - `domain/text`: `TextNormalizer`, used for dedup, and `LrcParser`.
  - `data/source`: `MusicSource` and `MusicSourceRegistry`, plus `audius/`, `jamendo/` and `lrclib/`.
  - `data/network`: retry, cache headers, JSON config, lenient serializers, `ConnectivityObserver`.
  - `data/local/db`: Room. `data/local/prefs`: DataStore. `data/repository`: the repositories. `di/`: the Hilt modules.
- **Additions beyond the plan:**
  - `MusicSource` gained `freshFinds` and `popularArtists`, for Phase 6 and onboarding.
  - `Artwork` keeps the Audius `mirrors`.
  - `Track` carries `releaseDate`.
  - `CatalogResult` reports which sources failed and whether the app was offline, so each Home section can show its own state.
  - `HistoryRepository.throwback()` is ready for the Throwback mix.
  - `HiddenTrackEntity` keys are filtered out of every catalog list.
- **Fixture mode:**
  - `FixtureMusicSource` lives in the **debug** source set, so release builds don't contain it. It is bound through `@BindsOptionalOf`.
  - It serves the reference content: The Amber Fold, Afterglow Index, the "midnight" search results, the Iona Veyl profile, and the Apricot Receiver lyrics.
  - Fixture keys use the `fixture:` prefix, while each track's `source` is AUDIUS or JAMENDO so the A/J badges match the references.
- **Networking:**
  - One base `OkHttpClient`: 20 MB disk cache, 10 s connect and 20 s read timeouts, and `RetryInterceptor` (GET only, on 5xx or I/O errors, 2 retries with backoff starting at 400 ms).
  - Each API adds its own interceptors and a `CacheControlInterceptor`. Responses without cache headers are cached for 5 minutes.
  - Debug builds log bodies with `client_id` redacted.
- **Room:**
  - `LumenDatabase` v1 has 11 tables. The schema is exported to `app/schemas/` by the Room Gradle plugin.
  - Track snapshots use `@Upsert`, so liking or adding a track never deletes rows.
  - Playlist positions stay dense after a move or remove, inside one transaction.
  - `SchemaTest` checks the exported JSON against the live identity hash. Robolectric can't load test-only assets, so `MigrationTestHelper` tests should go in `androidTest` from v2 on.
- **Debug tool:** "Lumen Data" is a third debug launcher icon. It shows the trending lists from Audius and Jamendo, the Audius host, network state, Fixture mode and library counts, and logs them under the `LumenData` tag.
- **Tests:**
  - 95 new tests, 249 in total, all passing.
  - Contract tests for every endpoint, plus minimal-payload and error cases.
  - Host provider: cache, staleness, fallback, and failover on 503 and on a dropped connection.
  - Retry and cache interceptors.
  - Room: likes, playlist reorder and remove, summaries, play-event aggregation, throwback, follows, hidden tracks, search history trimming, mix cache, notifications.
  - Catalog: merge order, dedup, partial and total failure, hidden filter, Fixture mode, key routing, offline.
  - Paging: interleave, exhaustion, partial failure, offline.
  - Also: lyrics fallback and cache, `UserPreferences` round trip and clamping, the Fixture source, Data screen UI and screenshot (`src/test/screenshots/debug/`), normalizer and LRC parser, key parsing.
  - `LiveApiSmokeTest` is skipped unless `-Plumen.liveApi=true` is passed. On 2026-12-10 it passed against the real APIs: Audius stream `302`, Jamendo `mp31` audio served.
- **Config changes:**
  - Room Gradle plugin and `paging-testing` added to the catalog.
  - `ACCESS_NETWORK_STATE` permission added.
  - detekt now allows up to 20 functions per interface and 15 per object, and ignores overridden functions (API, DAO and `MusicSource` interfaces are wide by design).
  - Unit tests receive the `lumen.liveApi` system property.
  - The gallery's source-badge section shows only Audius and Jamendo, so its screenshot baseline is unchanged.
- **Interrupted check, since resolved:** the final `lint` run stopped because `~/Android/Sdk` and `/opt/jdk-21.0.13.1+2` were removed from the machine during the build (around 08:47). After the toolchain was reinstalled (see the Phase 4 Outcome), `lint` passes.

---

## Phase 4 — Playback Engine + System Media Controls (Screen 36)

**Goal:** Robust background playback with a queue, cache, notification, lock-screen controls and Bluetooth buttons.

### Tasks
1. **`PlaybackService : MediaSessionService`** (`playback/`)
   - `ExoPlayer` with `AudioAttributes(USAGE_MEDIA, CONTENT_TYPE_MUSIC)`, `handleAudioFocus = true`, `setHandleAudioBecomingNoisy(true)` and `WakeMode.NETWORK`.
   - **Data source chain:** `ResolvingDataSource` (maps `lumen://` → real URL by asking the source) → `CacheDataSource` (a `SimpleCache` with an LRU evictor sized by `cacheLimitMb`, and a cache key from `TrackKey`) → `OkHttpDataSource`.
   - A `MediaLibrarySession` with a callback so Android Auto and system media resumption get browsable roots (Recent, Liked, Mixes).
   - **Custom commands:** like/unlike and shuffle shown as `CommandButton`s in the notification.
2. **`PlayerController`** (singleton, UI-facing)
   - Wraps a `MediaController` and exposes `StateFlow<PlayerUiState>`: current track, isPlaying, position (ticked every 250 ms while visible), duration, buffered position, shuffle, repeat, queue, and context label ("Playing from playlist · Afterglow Index").
   - **Commands:** `play(tracks, startIndex, context)`, `playNext(track)`, `addToQueue(track)`, `move(from, to)`, `remove(index)`, `seekTo`, `skip`, `toggleShuffle`, `cycleRepeat`.
3. **`MediaItem` builder:** sets `mediaId = TrackKey`, `uri = lumen://…`, and `MediaMetadata` (title, artist, album, artwork URI, extras: source, license).
4. **History tracking:** a `PlaybackHistoryListener` writes `PlayEventEntity` rows when a track changes (counting listenedMs, and `completed` when ≥ 90%).
5. **Notification and lock screen (36):**
   - Media3's `DefaultMediaNotificationProvider` with a monochrome orb small icon and accent color.
   - Make sure there's full-resolution artwork (it shows behind the lock-screen and shade media controls on Android 13+).
   - **Note:** the lock screen and notification shade are drawn by the system UI. The app controls their **content** (artwork, title, artist, progress, buttons) but not their glass styling. On ColorOS phones, the system media card is already frosted. Reference 36 is the target for the content, and the visuals match as far as the system allows.
6. **Permissions:** `POST_NOTIFICATIONS` (Android 13+), requested the first time playback starts. Add `FOREGROUND_SERVICE_MEDIA_PLAYBACK` to the manifest.
7. **Error handling:** if a stream fails, skip to the next track after showing a `GlassSnackbar` ("Couldn't play this track"), and retry once with a freshly resolved URL.

### Tests
- Media3 Robolectric tests: queue operations, shuffle and repeat state, the resolver mapping `lumen://audius/track/x` to the expected URL, and the cache key function.
- `PlaybackHistoryListener`: a play event is written with correct `listenedMs`.
- Manual:
  - Background playback with the screen off for 10+ minutes.
  - Bluetooth headset play/pause/next.
  - Unplugging headphones pauses playback.
  - A phone call ducks or pauses playback.
  - Lock-screen controls work.
  - Swiping the app away keeps playback going while it's playing.
  - Notification like/shuffle buttons work.

### DoD
- [x] A debug button plays an Audius track and a Jamendo track back to back ("Play Audius → Jamendo" on the debug Lumen Data screen; `LivePlaybackSmokeTest` played a real Audius track and then a real Jamendo track through the app's own data-source chain on 2026-12-10; hearing it on the phone is left for the user's manual testing)
- [ ] Notification and lock-screen controls (36) show the correct art, title, artist, progress and buttons (built: Media3 notification with the Lumen small icon, accent color, full-size artwork, like and shuffle buttons; the system draws these, so this needs the user's on-device check)
- [x] Replaying a track uses the cache (no network in logs) (`PlaybackDataSourcesTest`: the second read makes no request and no stream lookup; the live test replayed the first track's opening 32 KB with 0 network requests)
- [x] Tests green

### Outcome (2026-12-10)
- **Toolchain reinstalled.** Java, the Android SDK and the Gradle caches had been removed from the machine. With the user's go-ahead, Temurin JDK 21.0.13.1 was installed to `~/.local/jdk/jdk-21.0.13.1+2`, and the SDK (command-line tools, platform-tools 37.0.3, platforms 37.0 and 37.2, build-tools 36.0.0) to `~/Android/Sdk`. Both are user-local; nothing system-wide was touched. The shell's `JAVA_HOME` still points to the old `/opt` path, so commands need `JAVA_HOME=$HOME/.local/jdk/jdk-21.0.13.1+2`. The SDK manager now runs through the new "Android CLI", which collects usage data unless `--no-metrics` is passed.
- **Where things live:** everything is in `playback/`.
  - `PlaybackService`: a `MediaLibraryService` with the ExoPlayer, the session, the notification and the browse tree.
  - `PlayerController`: the UI-facing singleton that wraps a `MediaController`.
  - `PlayerFactory` (with `StaleUrlLoadErrorPolicy`), `PlaybackDataSources`, `PlaybackCache`, `StreamResolver`/`CatalogStreamResolver`, `MediaItemFactory`, `LumenUri`.
  - `PlaybackHistoryTracker`, `PlaybackErrorRecovery`, `LibraryBrowseTree`, `SessionButtons`, `LumenNotificationProvider`, `LastQueueStore`, `PlaybackEvents`.
  - The Hilt wiring is in `di/PlaybackModule.kt`.
- **Data source order changed from the plan:** cache → resolver → OkHttp, instead of resolver → cache → OkHttp. The cache key comes from the `lumen://` URI (the `TrackKey`), so a cached track plays with no stream lookup and no network at all. With the plan's order, every Jamendo replay would still have called the API to resolve the URL.
- **Player setup:** music audio attributes with audio focus, pause when headphones unplug, network wake lock. The media cache is a `SimpleCache` in `cacheDir/media`, sized by `cacheLimitMb` (read once at startup), and its OkHttp client has no HTTP cache. Resolved stream URLs are kept in memory for 20 minutes.
- **Error handling:**
  - HTTP 4xx errors skip ExoPlayer's built-in retries (an expired signed URL won't recover by retrying it). Instead, `PlaybackErrorRecovery` drops the cached URL and reloads once.
  - If that also fails, it emits `PlaybackEvent.TrackFailed` ("Couldn't play this track") and skips to the next track. Other errors keep ExoPlayer's default retries.
  - The UI shows the event as a `GlassSnackbar` from Phase 5 on; the debug screen shows it as text.
- **Session:**
  - Like and shuffle are custom session commands, shown as notification buttons (heart filled or empty, shuffle on or off).
  - Liking from the notification writes to the library, and the heart follows the current track's like state.
  - `onAddMediaItems` puts back the playback URI that Media3 strips when items come from a controller.
  - The browse tree has Recent, Liked Songs, Mixes, and each cached mix.
  - `onPlaybackResumption` restores the last saved queue and position (saved on track change, on pause and when the service stops), so the system can resume playback.
  - Swiping the app away keeps the service running while music is playing; otherwise it pauses and stops.
- **History:** `PlaybackHistoryTracker` counts only time actually playing. It records an event on every track change or end, if at least 1 s was heard. `completed` means the track reached its end or at least 90% was heard. Queue tracks are snapshotted into Room, so history and resumption work offline.
- **Notification permission:** `NotificationPermissionPrompt` asks for `POST_NOTIFICATIONS` once, the first time playback starts (Android 13+), in `MainActivity` and the debug screen. The manifest adds `FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_MEDIA_PLAYBACK`, `WAKE_LOCK` and `POST_NOTIFICATIONS`, and declares the service with `foregroundServiceType="mediaPlayback"`.
- **Debug tool:** the Lumen Data screen gained a playback card. It shows the current track, state, position, queue position, source and context, plus the last playback error, with "Play Audius → Jamendo", play/pause and next buttons.
- **Tests:**
  - 34 new tests: URI mapping and cache keys, history tracking, MediaItem round trip, the data-source chain (resolve once, replay from cache, cache key stays stable when the URL changes), `PlayerController` queue commands on a real ExoPlayer, error recovery (retry with a fresh URL, then skip; the last track is reported without a skip; 5xx still retried internally), browse tree, buttons, saved queue, resolver caching, and play events written to Room.
  - `LivePlaybackSmokeTest` is opt-in (`-Plumen.liveApi=true`). It also needs a real-time wait loop, because Robolectric's virtual clock runs ahead of real network I/O.
  - The Data screen screenshot was re-recorded.
- **New dependency:** `kotlinx-coroutines-guava`, used to bridge Media3's `ListenableFuture` callbacks.

---

## Phase 5 — App Shell, Splash, Onboarding (Screens 01, 02, 03)

**Goal:** A first-run flow and the persistent shell (backdrop, nav bar, mini-player, overlay host, player layer).

### 5.1 App shell (`feature/shell`)
- `LumenRoot`: `LumenTheme` → `LumenBackdrop` (haze source) → `NavHost` → `MiniPlayerAndNavBar` → `ExpandablePlayer` (placeholder until Phase 9) → `OverlayHost`.
- Bottom content padding = nav bar + mini-player height + insets, provided through `LocalBottomChromePadding`, so lists scroll under the glass.
- The nav bar hides on detail screens? **No.** The references keep the mini-player and nav bar on the main screens and detail screens (10, 11, 12 show the mini-player). Keep the nav bar on main tabs, and show only the mini-player on detail screens.
- **Mini-player (component):**
  - 64 dp glass bubble: art 48 dp, title and artist, a thin progress line along the bottom (`progressGradient`), a 44 dp play bubble, and next.
  - Tap → expand the player.
  - Swipe left/right → next/previous, with a stretch follow and a spring snap.
  - Swipe up → expand.
- Predictive back enabled (`android:enableOnBackInvokedCallback="true"`).

### 5.2 Screen 01 — Splash (`01-splash.png`)
| Aspect | Spec |
|---|---|
| Layout | Full-screen backdrop, a centered glass orb (≈ 200 dp) with an inner glow, and the `lumen` wordmark below it |
| Implementation | The system `SplashScreen` API shows the static orb icon. Then a Compose `SplashOverlay` plays a bloom animation (the orb scales 0.8 → 1 on `bubble` and the mesh gradient blooms, about 900 ms) while `AppStartupViewModel` warms up: chooses the Audius host, loads preferences, and restores the last queue |
| Navigation | `onboardingDone` → Home, otherwise → OnboardingGenres |
| States | If startup takes over 3 s, continue anyway (offline-safe) |
| Motion | M11 orbs, orb breathe glow |

### 5.3 Screen 02 — Onboarding: Pick genres (`02-onboarding-genres.png`)
| Aspect | Spec |
|---|---|
| Layout | Back bubble, a 2-segment progress pill (top right), eyebrow "LISTENING PREFERENCES", title "What do you love to hear?", subtitle, centered wrapping `FlowRow` of 12 `GlassChip`s, "N genres selected" caption, full-width `BubbleButton` "→ Continue" |
| Data | `GenreCatalog` (Lo-fi, Electronic, Hip-Hop, Ambient, Indie, Jazz, Acoustic, House, R&B, Cinematic, World, Chill) |
| Rules | Minimum 1 genre to continue (button disabled → 50% alpha); no maximum |
| Motion | M5 chip pop, M10 chips bubble in, the Continue button squashes (M1) and its arrow nudges |
| Save | `selectedGenres` to DataStore when you continue |

### 5.4 Screen 03 — Onboarding: Pick artists (`03-onboarding-artists.png`)
| Aspect | Spec |
|---|---|
| Layout | Back, progress (2/2), title "Pick a few artists", glass search field, a 3-column grid of `CircleAvatar`s (≈ 84 dp) with names, glow rings on selected ones, "N artists selected" caption, "Done" button |
| Data | For each selected genre: Audius trending by genre → unique artists, plus Jamendo popular artists by tag. Searching uses `searchArtists` (debounced 300 ms) |
| Rules | Optional (Done is always enabled; "Skip" text if none are picked). Selected artists → `FollowedArtistEntity`; `onboardingDone = true` |
| Motion | The selected ring draws in (sweep animation) and the avatar pops (M5); grid stagger (M10) |
| States | Loading: shimmer circles. Error: an inline retry pill |

### Tests
- ViewModel: genre selection toggling, minimum rule, persistence; artist loading merges sources and dedups.
- UI: completing onboarding lands on Home, and relaunching skips onboarding.
- Screenshots 01/02/03 (Fixture). Visual parity check against the references.

### DoD
- [x] A fresh install shows splash → 02 → 03 → Home; a second launch shows splash → Home (`OnboardingFlowTest` launches the real `MainActivity` with Hilt in Fixture mode, completes both steps, lands on Home, then relaunches and goes straight to Home; trying it on the phone is left to the user)
- [x] The mini-player and nav bar float over the scrolling content, blurring it (the `shell-home` screenshot, plus a throwaway probe with red and yellow bands under the nav bar, showed content blurred through the glass)
- [x] Parity check passed for 01, 02, 03 (side-by-side with the references; remaining gaps are listed in the Outcome)

### Outcome (2026-12-10)
- **Where things live:**
  - `feature/shell/`:
    - `LumenRoot.kt`: `LumenApp` (stateful, Hilt) and the stateless `LumenShell`.
    - `AppStartup.kt`: `AppStartupViewModel`, `StartupTask`, `StartDestination`.
    - `SplashOverlay`, `BottomChrome` (`LocalBottomChromePadding`), `MiniPlayer`, `MiniPlayerSwipe` (pure swipe rules), `MiniPlayerViewModel`, `PlayerActions`.
    - `ExpandablePlayer`: a Phase 9 placeholder that slides up, with drag-down dismiss and back handling.
    - `ComingSoonScreen`: Search, Library and Profile until their phases.
  - `navigation/`: type-safe `@Serializable` routes, `TopLevelDestination`, `ChromeMode` (None / MiniPlayerOnly / Full) and `LumenNavHost`.
  - `feature/onboarding/`: the genres and artists screens and their view models, `OnboardingChrome` (header, step progress, intro, bottom bar) and `OnboardingTags`.
  - `feature/home/`: an interim Home (greeting, the user's genres, Trending rows that play) that Phase 6 replaces.
  - `di/StartupModule.kt`: the startup tasks, as a Hilt multibinding set.
- **Startup:** Two tasks run in the app scope: the Audius host warm-up (skipped in Fixture mode or offline) and the last-queue restore. The splash waits for them at most 3 s, then routes using `onboardingDone`. The restore loads the saved queue paused at the saved position with no `prepare()`, so no notification appears until the user presses play. It only runs if the player is still empty. `PlaybackService.onPlaybackResumption` now shares the same `SavedQueue.resolve` logic.
- **Mini-player gestures:** tap expands. Swiping left or right skips (25% of the width, or a 600 dp/s fling). Swiping up expands. The axis locks on the first movement; the drag rubber-bands with stretch and squash and springs back. Next and previous are also accessibility actions.
- **Design-system changes:**
  - `GlassChip` gained a `Large` size (52 dp, 17 sp). The check trims the padding so selected chips grow only slightly, as in the reference.
  - `CircleAvatar` now animates its ring sweep and keeps a resting glass ring.
  - New text styles: `heroTitle`, `lead`, `chipLarge`.
  - `BubbleButton` takes a `leadingIconModifier` (used for the arrow nudge).
- **Bug fixed in `BubbleButton`:** since Phase 2 its highlight gradient was drawn as a rectangle outside the pill clip, so grey square corners showed behind every button. It is now clipped to the pill outline. 20 gallery baselines were re-recorded as a result, along with the avatar change.
- **Parity:** 01, 02 and 03 match the references in layout, sizes and wrapping (`src/test/screenshots/screens/`). Known differences:
  - The Robolectric captures have no status bar, so content sits about 20 dp higher than in the references.
  - Fixture artists have no photos, so avatars show gradient placeholders.
  - The accent fills are a little lighter than the references (Phase 2 tokens; to revisit in Phase 15 polish).
  - The orb asset is a different render from the one in reference 01.
- **Tests:** 327 unit tests (44 new):
  - View models: startup timeout and routing; genre toggle, minimum rule, persistence and restore; artists merge, dedup, debounce, cache, offline and failure retry, follow and finish, skip.
  - Queue restore, swipe rules, chrome heights, greeting.
  - Compose UI tests for both onboarding screens and the shell.
  - The Hilt end-to-end `OnboardingFlowTest`. It needed `hilt-android-testing` and `kspTest` in `app/build.gradle.kts`.
  - 6 new screenshots, including 360 dp small-screen variants of 02 and 03.
  - `MainActivityTest` (instrumented) now waits for the splash to hand over to the first screen.
  - ktlint, detekt, Lint, `verifyRoborazziDebug`, debug and release builds all pass. If Gradle reports "Number of loaded files in snapshots differs" from KSP, delete `app/build/kspCaches`.

---

## Phase 6 — Home & Made for You (Screens 04, 23)

### 6.1 Mix engine (`domain/usecase/BuildMixesUseCase`)
| Mix | Recipe |
|---|---|
| Daily Mix 1–4 | Top 4 genres from the last 30 days of play history (cold start: onboarding genres). Each mix = 40% liked or played tracks in that genre + 60% from Audius trending by genre and Jamendo by tag, shuffled with a seed from today's date. 30 tracks each |
| Fresh Finds | Audius underground trending + Jamendo `order=popularity_week`, filtered to your genres |
| New for you | The newest tracks from followed artists, plus Jamendo `releasedate_desc` in your genres |
| Throwback | Tracks played more than 30 days ago and not in the last 14 days |
| On Repeat | The top 30 most-played tracks in the last 30 days |

- Mixes are cached per day in `MixCacheEntity`. Mix artwork is a generated gradient-orb image (`MixArtGenerator`, Canvas → Bitmap, seeded by mix id + genre colors).
- A mix opens in the Playlist screen (Phase 8) as `Playlist(source = LOCAL, id = "mix:<id>")`.

### 6.2 Screen 04 — Home (`04-home.png`)
| Aspect | Spec |
|---|---|
| Header | Orb + `lumen` wordmark (left). Bell bubble with an unread glow dot and a 44 dp avatar (right). "Good morning/afternoon/evening/night" (by local time) as a 34 sp title |
| Filter chips | All · Music · Mixes · New. These filter which sections show (Music = Trending + Fresh releases, Mixes = Made for you, New = Fresh releases + New for you) |
| Shortcuts | A 2×3 grid of glass shortcut cards (art 40 dp + title): the 6 most recent contexts (playlists, albums, mixes, artists) from history; cold start uses the mixes |
| Made for you | A horizontal carousel of large glass mix cards (≈ 240×150 dp) with the title and genres on top. "›" opens 23 |
| Trending now | A horizontal row of glass track cards (art + title + artist), 2 per screen width; tap plays from the trending context |
| Fresh releases | Wide art tiles with the title written over the art |
| Recently played | Circular artist avatars with names. "›" opens 20 |
| Data | `HomeViewModel` combines: preferences, history, `CatalogRepository.trending()`, `newReleases()`, mixes. Each section loads on its own (with its own shimmer) |
| Motion | M10 sections, M1 on every card, M2 overscroll, M12 pull-to-refresh (forces a mix and trending refresh) |
| States | Offline: sections with no cached data hide, and a small "Offline · showing your library" glass banner appears |

### 6.3 Screen 23 — Made for you (`23-made-for-you.png`)
| Aspect | Spec |
|---|---|
| Layout | Back + eyebrow, title "Made for you", a vertical list of wide glass mix cards (title + subtitle on the left, art on the right): Daily Mix 1–4, Fresh Finds, New for you, Throwback, On Repeat |
| Interaction | Tap → Playlist(mix); long-press → quick-play with a squash |
| States | A mix with fewer than 5 tracks is hidden (for example, On Repeat for new users) |

### Tests
- `BuildMixesUseCase`: deterministic per day, genre weighting, cold-start fallback, dedup and hidden-track filtering.
- `HomeViewModel`: chip filtering; one section failing doesn't affect the others; greeting by hour (with an injected `Clock`).
- UI: tapping a shortcut navigates; tapping a trending card starts playback and the mini-player appears.
- Screenshots and parity: 04, 23.

### DoD
- [x] Home renders real data from both sources, with the mini-player showing the current track (merged Audius + Jamendo results and tap-to-play into the mini-player verified in tests; the live check on the phone awaits the user)
- [x] Mixes stay the same all day and change the next day
- [x] Parity check passed for 04, 23 (side-by-side with the references; remaining gaps are listed in the Outcome)

### Outcome (2026-12-10)
- **Where things live:**
  - `domain/model/Mix.kt`: `Mix`, `MixKind` (Daily, Fresh Finds, New for you, Throwback, On Repeat), mix ids (`daily-1`…`daily-4`, `fresh-finds`, …) and the `local:mix:<id>` playlist key.
  - `domain/usecase/`:
    - `MixComposer`: the pure recipe. It handles the date seed, genre pairing and the 40/60 personal/catalog blend, plus dedup and hidden-track filtering.
    - `BuildMixesUseCase`: the data plumbing and the per-day cache.
  - `core/designsystem/theme/GenrePalette.kt` and `core/designsystem/component/MixArtwork.kt`: `MixArtGenerator` draws a seeded orb with light ribbons, as a Compose `DrawScope` or as a `Bitmap`.
  - `feature/home/`: `HomeViewModel`, `HomeUiState` (`HomeFilter`, `HomeSection`, `SectionState`), `HomeScreen`, `HomeCards`, `HomeStatus` (offline banner, retry pill), `HomeTags`, `HomeActions`, `Greeting`.
  - `feature/mix/`: `MadeForYouViewModel`, `MadeForYouScreen`, `MixPresentation` (titles, subtitles, art per mix).
  - `navigation/ContentTarget.kt`, plus new routes for Made for you, Playlist, Album, Artist, Liked, Recently played and What's new. Screens that later phases build open a `PendingScreen` with a back button.
- **Mix engine:**
  - Ranking and pairing:
    - Genres are ranked by 30-day listening history, then the onboarding genres.
    - Each Daily Mix pairs a top genre with a related one from a fixed affinity map (for example Ambient · Lo-fi, as in the reference).
    - Genre names from the sources (`Lo-Fi`, `Hip-Hop/Rap`, `Soundtrack`…) map to catalog genres through `GenreCatalog.match`.
  - Building a Daily Mix:
    - It draws on liked tracks plus the user's most-played tracks (40%) and trending-by-genre from both sources (60%). It is topped up from the user's own tracks when the catalog is short.
    - It is shuffled with `Random(epochDay * 31 + mixId.hashCode())`.
  - Caching:
    - Mixes are cached per day in `mix_cache`, including their genres in a new `genreIds` column (Room v2, AutoMigration 1→2). Today's mixes and their names are therefore stable even if history changes during the day.
    - A forced refresh offline, or a build where every catalog request failed, keeps the existing cache.
    - Mixes with fewer than 5 tracks are hidden.
- **Home:**
  - Each section has its own state (Loading shimmer / Ready / Failed with a retry pill).
  - Shortcuts:
    - Built from the 6 most recent playback contexts. Mixes, Liked songs, playlists, albums and artists are each resolved and cached.
    - Filled up with mixes on a cold start.
  - Recently played shows distinct artists from history; avatars come from the source and fall back to the track art.
  - Pull-to-refresh forces new mixes, Trending and Fresh releases.
  - Offline:
    - The banner shows.
    - Sections without cached data hide, and failed sections hide instead of showing a retry.
    - Missing sections reload when the connection returns.
  - Header behaviour:
    - The bell shows only when there are unread notifications, with the glow dot. It opens What's new.
    - The avatar opens Profile.
- **Parity-driven deviations from the spec table:**
  - Reference 04 renders about 13% smaller than our dp, so sizes were tuned to match its proportions: greeting 32 sp, avatar 36 dp, mix cards 226×110 dp, section titles 20 sp, compact 30 dp filter chips (new `GlassChipSize.Compact`).
  - Reference 04 has no bell, so it is hidden until something is unread.
- **Artwork placeholders:**
  - Fixture tracks and artists have no images, and real tracks sometimes miss covers. `ArtworkImage` and `CircleAvatar` now take a `placeholder` (a seeded `MixArtSpec`) drawn behind the image.
  - Shortcuts, track cards, fresh tiles, artist bubbles, the mini-player and the expanded player use it.
- **Parity:** 04 and 23 match the references in layout and section order (`src/test/screenshots/screens/04-home.png`, `23-made-for-you.png`, plus `04-home-loading` and `04-home-offline`). Known differences:
  - There is no status bar in the Robolectric captures.
  - Generated orb art stands in for the reference photos and illustrations.
  - The Trending row shows 2 cards plus a peek of the third, as specified, rather than the reference's exactly two.
- **Build changes:**
  - `app/schemas` is added to the debug assets so `MigrationTestHelper` can load the exported schemas under Robolectric.
  - `ksp.incremental=false` is set in `gradle.properties`, because KSP's incremental snapshots kept failing with "Number of loaded files in snapshots differs".
- **Tests:** 367 unit tests (40 new):
  - `MixComposerTest`: same order all day, new order the next day, a 12/18 split, top-up, hidden and duplicate filtering, genre pairing.
  - `BuildMixesUseCaseTest`: cold start uses the onboarding genres, the cache serves the same mixes without network all day, a rebuild the next day, offline refresh keeps the cache, history decides the lead genre, hidden tracks are excluded, On Repeat and Throwback appear.
  - `LumenDatabaseMigrationTest` (1→2) and `GenreCatalogMatchTest`.
  - `HomeViewModelTest`: greeting from the injected `Clock`; Trending failing on both sources leaves the other sections intact; retry; filters; offline with cached mixes; reconnect reload; recent contexts and artists; `playTrending` queues the trending list at the tapped index on a real test ExoPlayer.
  - Compose UI tests: shortcut navigation, trending tap, filter, "›", retry, offline, bell, Made-for-you tap / play / long-press.
  - `HomePlaybackShellTest`: Home inside `LumenShell` with a real `PlayerController`; tapping a trending card starts playback and the mini-player appears with that track.
  - Hilt end-to-end `HomeFlowTest` in Fixture mode: shortcut → Playlist screen; "›" → Made for you → mix → Playlist screen. A full end-to-end playback test isn't possible here, because `MediaController` can't bind to `PlaybackService` under Robolectric; the shell test covers that path instead.
  - The old `shell-home` screenshot was replaced by four Phase 6 screenshots.
  - ktlint, detekt, Lint (only the existing dependency-version notices remain), `verifyRoborazziDebug`, debug and release builds all pass.

---

## Phase 7 — Search & Genres (Screens 05, 06, 07, 35c)

### 7.1 Screen 05 — Search browse (`05-search-browse.png`)
| Aspect | Spec |
|---|---|
| Layout | Header (wordmark + avatar), title "Search", a large `GlassTextField` "What do you want to hear?", "Recent searches" as removable glass pills, "Browse all" as a 2-column grid of genre tiles (each a gradient glass tile with tilted abstract art in the corner) |
| Data | `SearchHistoryEntity` (last 8); `GenreCatalog` with bundled tile art (`res/drawable-nodpi/genre_*.webp`, made from abstract gradients) |
| Motion | Tapping the field morphs it into the results state (the header collapses and the field moves up on `morph`); tiles use M1 + M10 |

### 7.2 Screen 06 — Search results (`06-search-results.png`)
| Aspect | Spec |
|---|---|
| Layout | Search field with the query + clear, `SegmentedPills` (Top · Songs · Artists · Albums · Playlists) with the M3 liquid indicator, "Top result" large glass card, then Songs (rows with art, title, artist, `SourceBadge`, ⋯), Playlists, Artists |
| Data | Debounce 300 ms, min 2 chars. Top tab = first page of each type with a best-match score (exact title or artist match > prefix > contains, ties broken by play count). Other tabs = Paging 3 lists merged across sources |
| Interaction | Tapping a song plays it (with the search results as the queue context); ⋯ opens the Track options sheet (Phase 9 — a stub sheet until then); the query is saved to history when a result is tapped |
| States | Loading: shimmer rows. **35c No results:** `EmptyState` with a magnifier orb, "No results for 'xyz'", and suggestion pills (spelling fix, genres) |

### 7.3 Screen 07 — Genre page (`07-lo-fi-nights.png`)
| Aspect | Spec |
|---|---|
| Layout | A large hero (genre art, about 300 dp, fading into the backdrop), eyebrow "GENRE", title (for example "Lo-fi Nights"), subtitle. Sections: "Popular playlists" (cards), "Top tracks" (numbered rows), "Artists to follow" (avatars + Follow pill) |
| Data | Audius trending by genre + playlist search with the genre term; Jamendo tracks by tag; artists taken from the top tracks (unique) |
| Motion | Hero parallax (moves at 0.5× scroll speed) and stretch-zoom on overscroll (the hero scales up when pulled down: M2 applied to the hero) |

### Tests
- `SearchViewModel`: debounce, cancellation of the previous query, best-match ranking, history save, empty → 35c.
- Paging merge: interleaving keeps the source order, end of pagination.
- UI: type a query → results → switch tabs → tap a song → it plays.
- Screenshots and parity: 05, 06, 07, 35c (right panel).

### DoD
- [x] Searching "midnight" (or any term) returns merged results with source badges (verified in fixture mode end to end and with two fake sources in tests; the live check on the phone awaits the user)
- [x] Genre tiles open genre pages with real content (Lo-fi tile → genre page with playlists, top tracks and artists, in a Hilt end-to-end test)
- [x] Parity check passed for 05, 06, 07, 35c (side-by-side with the references; remaining gaps are listed in the Outcome)

### Outcome (2026-12-10)
- **Where things live:**
  - `domain/search/`:
    - `SearchRanking`: match levels (exact > prefix > contains on normalized text), ties broken by play count or followers, with source order kept when scores are equal. `pickTop` compares the main field of the best song, artist, album and playlist; on a tie the song wins.
    - `SearchSuggestions`: suggestions for 35c. In order: spelling fixes (Levenshtein, queries of 3+ characters), the first followed artist or recent search, the first genre as its page, then other genre names. At most 3.
  - `data/repository/`:
    - `SearchRepository.top()`: fetches the first page of songs, artists, albums and playlists from each source in parallel, then interleaves, dedups and ranks them. Results report offline, failed sources and "every source failed". `SearchTab` gains `Top`. History keeps 8 entries; the minimum query length is 2.
    - `CatalogRepository.searchPlaylists()` and `GenreCatalog.browseOrder`.
  - `feature/search/`: `SearchViewModel`, `SearchUiState` (`TopState`: Idle, Loading, Ready, Empty, Offline, Failed), `SearchScreen` (header, morphing field, browse), `SearchResults` (Top tab and paged tabs), `SearchEmptyStates` (35c, offline, error), `SearchCards` and `SearchTopCard` (genre tile, result rows, top result card, shimmer), `SearchRequests` (a singleton other screens use to open Search on a query and tab), `SearchTags`, `SearchActions`.
  - `feature/genre/`: `GenreViewModel`, `GenreScreen` (hero and sections), `GenreArtists`, `GenrePresentation` (art, tint, page title and tagline for each of the 12 genres).
  - `feature/player/TrackOptionsStub.kt`: the stub Track options sheet (Play next, Add to queue, with a toast) until Phase 9.
  - Design system: `LiquidTabPills` (scrolling tab pills with the M3 liquid accent indicator), `GlassPill` (removable pills, long-press with a haptic), `LumenWordmark` (shared with Home). `SourceBadge` takes a size.
  - Navigation: `GenreRoute(id)` belongs to the Search tab, so the genre page keeps the full nav bar with Search selected. Reselecting a tab pops back to its root.
- **Search behaviour:**
  - Queries are debounced by 300 ms (immediate under 2 characters) and run with `collectLatest`, so a newer query cancels the one in flight. Clearing the field returns to browse at once.
  - Offline shows the offline state and retries when the connection returns. If every source fails, an error state with Retry is shown.
  - Tapping a song plays it with the results as the queue (`PlaybackContext` type `search`). A query is saved to history only when a result is tapped or played. The keyboard hides on scroll and on the IME Search action.
  - Recent searches are pills: tap to search again, long-press to remove, or "Clear" to remove all.
- **Genre page:**
  - Data:
    - Trending by genre from both sources (top 10).
    - Playlists from a playlist search on the genre name, keeping those with tracks.
    - Artists to follow: up to 8 unique artists from the top tracks, with avatars fetched from the source and a fallback to the track art.
  - Each section loads, fails and retries on its own. Missing sections reload when the connection returns.
  - Motion:
    - The hero moves at 0.5× the scroll speed.
    - Pulling down zooms and stretches the hero, driven by the elastic overscroll's `visualOffset`.
    - Sections bubble in with a stagger.
  - The "›" next to Popular playlists and Artists to follow opens Search on the genre name, on the Playlists or Artists tab.
- **Genre art:** 12 abstract 640×640 WebP tiles in `res/drawable-nodpi/genre_*.webp` (about 150 KB in total), generated by `tools/genre_art.py`. Run it with `python3 tools/genre_art.py app/src/main/res/drawable-nodpi`; it needs Pillow and NumPy.
- **Fixtures:** added the "Opal Relay" track and the "Low Sun Club" and "Dune Register" Lo-fi playlists, appended at the end so the Home shortcuts are unchanged. The fixture playlist search also matches descriptions.
- **Parity-driven deviations from the spec table:**
  - Search header: wordmark only, no avatar (as in reference 05).
  - Top tracks have no visible numbers (as in reference 07).
  - Artists to follow use a small follow badge on the avatar instead of a Follow pill, to match reference 07.
  - The genre hero is a rounded glass card about 210 dp tall, inset 16 dp, rather than a 300 dp full-bleed hero (as in reference 07).
  - 35c is shown in the active search layout (back button and field) instead of under the big "Search" title.
- **Parity:** 05, 06, 07 and 35c match the references in layout and section order (`src/test/screenshots/screens/05-search-browse.png`, `06-search-results.png`, `07-lo-fi-nights.png`, `35c-no-results.png`, plus `06-search-results-loading`, `07-lo-fi-nights-loading` and `35-search-offline`). Known differences:
  - There is no status bar in the Robolectric captures.
  - Generated orb art stands in for the reference photos.
  - For "midnight", the ranking puts the prefix matches Midnight Filament and Midnight in Silt above Mica at Midnight (a "contains" match), as the spec's ranking rule requires; the reference shows Mica at Midnight first.
- **Test environment note:** paging-compose dispatches on Compose's process-wide `AndroidUiDispatcher.Main`. Robolectric reuses the JVM and clears the main looper between tests, so a test that ends with work pending (for example `HomeScreensTest`) leaves that dispatcher stuck, and later paged lists stay in Loading. The Search UI tests call `reviveSharedUiDispatcher()` first. This can't happen on a device.
- **Tests:** 422 unit tests (55 new):
  - `SearchRankingTest`, `SearchSuggestionsTest`.
  - `SearchRepositoryTopTest`: merge and dedup across sources, one source down, one endpoint failing, every source down, offline without network calls, no matches.
  - `InterleavedPagingSourceTest`: 2 new cases, for source order with duplicates and the end of pagination.
  - `SearchViewModelTest` (virtual time): debounce, fast typing searches only the last query, a slow query is cancelled and never shown, ranking, tap-to-play with history save, empty → suggestions, offline then reconnect, retry, clearing the query, 1-character queries, exit, removing a recent search, requests from the genre page, paged songs interleaved.
  - `GenreViewModelTest`: both sources, unique artists with avatars, partial and full failure with retry, follow toggle, play from a track, "›" request, unknown genre, offline then reconnect.
  - `SearchPlaybackShellTest`: Search inside `LumenShell` with a real `PlayerController`. Type "midnight" → results → Songs tab → tap a song → it plays and the mini-player shows it.
  - Hilt end-to-end `SearchFlowTest` in fixture mode: Search tab → Lo-fi tile → genre page with content → back; type "midnight" → results → Playlists tab.
  - `Phase7ScreenshotTest`: 7 screenshots. The existing 04 and 23 baselines still pass after the `LumenWordmark` refactor.
  - ktlint, detekt, Lint (only the existing dependency-version notices remain), `verifyRoborazziDebug`, debug and release builds all pass.

---

## Phase 8 — Content Detail Pages (Screens 10, 11, 12, 25)

All three share `DetailScaffold`: collapsing `GlassTopBar`, hero area, action row, track list, and a backdrop tinted by the hero artwork's palette.

### 8.1 Screen 10 — Playlist detail (`10-playlist-detail.png`)
| Aspect | Spec |
|---|---|
| Layout | Back + eyebrow "PLAYLIST", centered square artwork (≈ 220 dp, radius 28) with a soft reflection, title, owner avatar + name, "N tracks · 2h 14m". Action row: like, download, share, ⋯, then on the right a 56 dp `PlayBubble` + shuffle bubble. A "Tracks" list of rows with art, title, artist, duration and ⋯ |
| Data | Remote playlists (Audius/Jamendo), local playlists (Room), and mixes (`MixRepository`) |
| Interaction | Play = play everything from index 0; shuffle; tapping a row plays from that index; ⋯ → Track options; the playlist ⋯ → Edit (local only), Add to queue, Share |
| Motion | Artwork parallax + stretch-zoom on overscroll; the top bar title fades in when the hero title scrolls under it |

### 8.2 Screen 11 — Album detail (`11-album-detail.png`)
| Aspect | Spec |
|---|---|
| Layout | Like 10, with eyebrow "ALBUM", artist line, year, "Album · N tracks · release date", numbered track rows, and a "More by this artist" carousel |
| Data | Audius albums (playlists flagged as albums); Jamendo `albums` + `albums/tracks` |

### 8.3 Screen 12 — Artist profile (`12-artist-profile.png`)
| Aspect | Spec |
|---|---|
| Layout | A full-bleed hero image (≈ 360 dp) fading into the backdrop, back bubble, eyebrow "ARTIST", big name, stat line, `+ Follow` glass pill, 64 dp `PlayBubble` at the right. "Popular" (5 numbered rows with durations), "Discography" with `SegmentedPills` Albums/Singles and a carousel, "Fans also like" (avatars, "›"), "ABOUT" glass card with the bio |
| Data | The stat line shows **followers** (Audius `follower_count`) instead of "monthly listeners", which neither source provides; it's hidden for Jamendo. Popular = the artist's top tracks by play count. Related = Audius related artists; Jamendo artists sharing tags. If there's no bio, the About card is hidden |
| Interaction | Follow toggles `FollowedArtistEntity` with a chip pop (M5) and a confirm haptic; Play plays the popular tracks |
| Motion | Hero stretch-zoom, M3 on the Albums/Singles pills |

### 8.4 Screen 25 — Song credits sheet (`25-song-credits.png`)
| Aspect | Spec |
|---|---|
| Layout | `GlassSheet`: track art + title + artist, then labeled rows: Performed by, Written by, Produced by, Source (Audius / Jamendo, with a link), License (for example "CC BY-SA 4.0", opening the license URL) |
| Data | Whatever the source provides; missing fields are hidden. License and source are always shown (needed for attribution) |

### Tests
- `DetailViewModel`s: loading, success, error; local vs. remote playlist; total duration formatting.
- UI: Follow toggles and persists; playing from row 3 starts at index 3; the credits sheet opens from track options.
- Screenshots and parity: 10, 11, 12, 25.

### DoD
- [x] Every Audius and Jamendo playlist, album and artist opens and plays (both sources wired, tested with fakes and fixtures; live content on the phone awaits the user's check)
- [x] Credits show source and license for every track ("Not specified by the artist" when the source gives no license)
- [x] Parity check passed for 10, 11, 12, 25

### Outcome (2026-12-10)
- **Where things live:**
  - `feature/detail/`:
    - `DetailScaffold`: palette tint layer, `LazyColumn` padded for the bottom chrome, a glass top bar (back, eyebrow, ⋯) whose title fades in as the hero title passes under it (`CollapsingTitleState`), and `DetailStatus` for loading, failed, offline and not-found states.
    - `DetailComponents`: `CoverHero` (parallax, stretch-zoom on overscroll, mirrored reflection), `MetaLine`, `DetailActionRow`, `DetailTrackRow` (three row styles), `CollectionCard`, `DetailTags`. `DetailText` holds the detail type scale measured from the references.
    - `DetailSupport`: share via an `ACTION_SEND` chooser, the collection options sheet (Add to queue, Share, Go to artist), shimmer.
    - Screens: `PlaylistDetailScreen`, `AlbumDetailScreen`, and `ArtistScreen` with `ArtistHero`. Each is a stateless `*Content` composable over `*UiState` plus `*Actions`.
    - ViewModels: `PlaylistDetailViewModel` (loading via `PlaylistDetailLoader`), `AlbumDetailViewModel`, `ArtistViewModel`.
  - `feature/player/SongCreditsSheet.kt`: `OverlayController.showCredits(track)`. The Track options stub gains Song credits, Go to album and Go to artist.
  - Data:
    - `Track.credits` (`TrackCredits`: written by, produced by).
    - `shareUrl` on `Artist`, `Album` and `Playlist`; Jamendo falls back to `jamendo.com/<kind>/<id>`.
    - `Playlist.ownerAvatar` (Audius).
    - `JamendoMusicSource.relatedArtists`: the artist's top 3 genre tags, then a fuzzy-tag pool, deduped artists excluding self.
    - `SavedCollectionRepository` with the new `saved_collections` table (Room v3, AutoMigration 2→3).
  - `domain/text/DurationFormat.kt`: `DurationFormat.total` ("2h 14m", rounded to the nearest minute) and `CompactCount` ("1.2M").
  - Design system: `GlassChip` takes an optional `leadingIcon` (the "+ Follow" pill).
- **Behaviour:**
  - Playlist keys route by origin:
    - `local:mix:<id>` is a daily mix, from today's mixes.
    - `local:<id>` is a local Room playlist, observed live so edits show at once.
    - Anything else is a remote playlist from Audius or Jamendo.
  - Play starts at index 0; shuffle turns on shuffle mode from a random start; tapping a row plays the whole list from that row. The playback context type is `playlist`, `mix`, `album` or `artist`.
  - Long-pressing a row (or its accessibility action) opens Track options; the rows have no visible ⋯, as in the references.
  - The heart saves remote playlists and albums to the library (it is hidden for mixes and local playlists). Download shows a "later update" toast (Phase 12). Edit for local playlists comes in Phase 10.
  - Total duration shows only when every track is loaded, since Audius and Jamendo list counts can exceed the loaded tracks. The album meta line reads "artist · year · Album", with "Released d MMMM yyyy" and the track count above the rows. "More by this artist ›" opens the artist.
  - Artist:
    - Popular is the top 5 tracks by play count; Discography has Albums and Singles pills; "Fans also like" (no ›) shows related artists. About is hidden without a bio, and the followers line without a follower count.
    - Follow persists to `followed_artists` with a chip pop and a confirm haptic.
  - Song credits: Performed by is always shown; Written by and Produced by only when the source gives them, which neither real source does today (the fixture Apricot Receiver carries the reference credits). Source and License are always shown and open the share and license links.
  - Detail-to-detail navigation pushes a new entry (no `launchSingleTop`), so album → artist → album stacks correctly.
  - Error states: offline (reloads when the connection returns), source failure with "Try again", and "Not available" for missing items.
- **Tests:** 466 unit tests (44 new, 3 skipped) pass. New tests:
  - ViewModels: remote, local (live), mix, missing, failure/retry and reconnect for the playlist; album and artist load and error paths; row 3 plays at index 3; shuffle; saved toggles; follow.
  - Data: `DurationFormat`/`CompactCount`, `SavedCollectionRepository`, migration 2→3, Jamendo related artists.
  - UI: shell tests (Follow toggles and persists; row 3 starts at index 3; credits from Track options with and without credits).
  - A Hilt flow (genre → artist → follow → back; search → album → credits).
  - `HomeFlowTest` now lands on the real playlist page.
  - Screenshots: 10 (plus loading and offline), 11, 12 and 25 (over Now Playing). Parity checked side by side.
  - ktlint, detekt, Lint (6 existing NewerVersionAvailable warnings), screenshot checks, debug and release builds pass.
- **Known gaps:**
  - Live content from both sources has not been checked on the phone yet.
  - Playback from the Hilt flow tests can't bind the media service under Robolectric, so playback is covered by the shell tests instead.
  - The Phase 9 Track options sheet will replace the stub that now holds the credits entry.

---

## Phase 9 — Player Experience (Screens 13, 14, 15, 16, 26, 27, 28)

### 9.1 Screen 13 — Now Playing (`13-now-playing.png`)
| Aspect | Spec |
|---|---|
| Container | `ExpandablePlayer`: an `AnchoredDraggable` layer with Collapsed (mini-player) and Expanded (full screen) states; M7 morph between them |
| Layout | Top: chevron-down bubble, eyebrow "PLAYING FROM PLAYLIST" + context name, ⋯ bubble. Square artwork card (≈ 340 dp, radius 28, glow shadow in the artwork color). Eyebrow album name, title (30 sp Bold), artist (links to 12), heart bubble (M9). `SeekBar` (M4) with elapsed and total times. Controls: shuffle, previous, 88 dp `PlayBubble` (M8), next, repeat (active = accent with a dot). Bottom row: output device chip "This phone" (→ 28), share (→ 26), queue (→ 15). A "Lyrics" glass card peeking at the bottom (→ 14) |
| Backdrop | The full-screen mesh uses the artwork palette (from Phase 2), and orbs drift |
| Gestures | Drag down to collapse (stretch + squash); swipe the artwork left/right → next/previous (the artwork follows the finger with rubber-band, then the next artwork springs in); double-tap the artwork → like |
| ⋯ menu | Opens the Track options sheet (16) |

### 9.2 Screen 14 — Lyrics (`14-lyrics.png`)
| Aspect | Spec |
|---|---|
| Layout | Full-screen lyrics page over the blurred artwork colors: eyebrow "LYRICS", large lines (26 sp SemiBold). The current line is bright, past lines dim (45%), upcoming lines semi-transparent (70%). Mini controls at the bottom (art, title, artist, play bubble, progress) |
| Data | `LyricsRepository`: Jamendo lyrics (unsynced) → LRCLIB synced LRC → "Lyrics aren't available for this song" empty state. The parsed LRC is cached in memory per track |
| Behavior | Synced: the current line auto-scrolls to about 35% from the top using a `stretch` spring; tapping a line seeks to it; manual scrolling pauses auto-scroll for 3 s. Unsynced: a plain scrolling text block |
| Setting | Hidden if "Show lyrics" is off (32) |

### 9.3 Screen 15 — Queue (`15-queue.png`)
| Aspect | Spec |
|---|---|
| Layout | Header "Queue", a "Now playing" glass card, "Next in queue" (user-added, with drag handles), "Next from: <context>" list, bottom glass bar with Shuffle, Repeat and Sleep timer pills |
| Interaction | Drag to reorder (Reorderable + M13) → `PlayerController.move`; swipe left to remove (a red glass reveal with a stretch); tap → jump to that item |

### 9.4 Screen 16 — Track options sheet (`16-track-options.png`)
| Aspect | Spec |
|---|---|
| Layout | `GlassSheet` over a dimmed, extra-blurred screen: handle, art + title + artist header, divider, rows with icons: Like, Add to playlist, Add to queue, Go to album, Go to artist, Share, Download, Song credits, Sleep timer, Hide song |
| Behavior | One shared `TrackActionsHandler` runs every action, and the sheet is reused everywhere a ⋯ appears. "Hide song" adds a `HiddenTrackEntity` and filters the song from mixes, search and autoplay, with an Undo snackbar |

### 9.5 Screen 26 — Share sheet (`26-share.png`)
| Aspect | Spec |
|---|---|
| Layout | `GlassSheet`: eyebrow, title "Share track", a preview **share card** (glass card with art, title, artist, `lumen` wordmark), and a row of target bubbles: Copy link, Save image, Instagram Stories, WhatsApp, More |
| Implementation | The card is drawn with `rememberGraphicsLayer()` → `toImageBitmap()` → PNG in `cacheDir/share/` → `FileProvider` URI. Copy link = the source `shareUrl` (Audius permalink or Jamendo shareurl). App targets use `Intent.ACTION_SEND` with `setPackage` (hidden if the app isn't installed); More = the system chooser |

### 9.6 Screen 27 — Sleep timer sheet (`27-sleep-timer.png`)
| Aspect | Spec |
|---|---|
| Layout | `GlassSheet`: title, a glowing circular dial with the remaining time ("24:00 remaining"), options 5 / 15 / 30 / 45 min / 1 hour / End of track (the selected one is an accent row with ✓), "Turn off" pill |
| Logic | `SleepTimer` lives inside `PlaybackService` (it survives the UI going away): a coroutine countdown, then the volume fades out over 10 s, then pause. "End of track" pauses on the next track transition. The state is shown on the Now Playing timer icon |
| Motion | The dial ring drains smoothly; M14 on selection |

### 9.7 Screen 28 — Output devices sheet (`28-output-devices.png`)
| Aspect | Spec |
|---|---|
| Layout | `GlassSheet` "Listening on": rows for This phone (active, glowing ✓), Bluetooth devices, wired, USB, plus a Volume `JellySlider` |
| Logic | `AudioManager.getDevices(GET_DEVICES_OUTPUTS)` filtered to speaker, Bluetooth A2DP/LE, wired and USB, refreshed through `AudioDeviceCallback`. Choosing one uses `ExoPlayer.setPreferredAudioDevice(info)`. "More devices…" opens the system output switcher (`MediaRouter.showSystemOutputSwitcher` / `MediaRouter2`). Volume = `AudioManager` STREAM_MUSIC |

### Tests
- `ExpandablePlayer`: the state machine for drag thresholds and velocity (Compose UI test with `swipeDown`/`swipeUp`).
- LRC parser: timestamps, multiple timestamps per line, offset tag, malformed lines.
- `SleepTimer`: fake clock → pause at the deadline; end-of-track mode.
- Queue reorder maps to the right `moveMediaItem` calls.
- Share card bitmap is created and the URI is granted.
- Output device filter mapping.
- Screenshots and parity: 13, 14, 15, 16, 26, 27, 28.
- Manual: the expand/collapse gesture feel at 120 Hz; switching to Bluetooth and back.

### DoD
- [x] The mini-player ↔ full-player morph is smooth and can be interrupted mid-gesture
- [x] All player sheets work and blur the player behind them
- [x] Parity check passed for 13, 14, 15, 16, 26, 27, 28

---

## Phase 10 — Library & Playlists (Screens 08, 09, 17, 18, 19, 20, 35b)

### 10.1 Screen 08 — Your Library (`08-your-library.png`)
| Aspect | Spec |
|---|---|
| Layout | Avatar (left); search bubble + accent "+" bubble (right). Title "Your Library". Filter chips: Playlists · Artists · Albums · Downloaded. A sort row ("Recents" with a sort icon) and a grid/list toggle. A list of `GlassRow`s: Liked Songs pinned first (gradient heart art, "Pinned · 248 songs", pin icon), then playlists, artists (circular art) and albums with type subtitles and › |
| Data | `LibraryRepository.libraryItems(filter, sort)`: a union of local playlists, liked albums/playlists, and followed artists. Sort: Recents (last played or added), Recently added, Alphabetical, Creator |
| Interaction | "+" → 18; "Downloaded" chip → 21; search filters the list in place; long-press → pin/unpin, remove |
| Grid mode | 2 columns of art cards (M10) |
| **35b Empty** | `EmptyState`: bubble cluster orb, "Your library is empty", "Find music" pill → Search |

### 10.2 Screen 09 — Liked Songs (`09-liked-songs.png`)
| Aspect | Spec |
|---|---|
| Layout | Hero: a glowing glass heart orb (≈ 160 dp, animated sheen), title "Liked Songs", "N songs", play + shuffle bubbles, "Download" switch row, then the song list |
| Interaction | The Download switch queues every liked song for download (Phase 12; disabled with a "Coming soon" hint until then) |

### 10.3 Screen 17 — Add to playlist sheet (`17-add-to-playlist.png`)
- `GlassSheet`: title, "+ New playlist" accent pill (→ 18, which then adds the track), a search field, and a list of local playlists with art and round glass checkmarks (multi-select). "Done" applies the changes. Duplicates are prevented with a "Already in <name>" snackbar.

### 10.4 Screen 18 — Create playlist dialog (`18-create-playlist.png`)
- `GlassDialog`: "Give your playlist a name", a `GlassTextField` (autofocus, keyboard open, glowing caret), and Cancel / Create pills. Create is disabled while the name is blank. On create: insert `PlaylistEntity` → navigate to 10 (or return to 17).

### 10.5 Screen 19 — Edit playlist (`19-edit-playlist.png`)
| Aspect | Spec |
|---|---|
| Layout | Back + "Save". A cover picker (glass square with a camera bubble → Photo Picker `PickVisualMedia(ImageOnly)`, copied into app storage), name field, description field, and a track list with drag handles and remove (−) bubbles |
| Logic | Edits are kept in memory and applied in one transaction when you save; leaving with unsaved changes shows a discard dialog |

### 10.6 Screen 20 — Recently played (`20-recently-played.png`)
- Back + title. Rows grouped under sticky glass headers: Today / Yesterday / This week / Earlier, each with a timestamp. A "Clear history" pill (with a confirmation dialog). Data: `PlayEventEntity` grouped by context and track.

### Tests
- DAO: library union queries, sort orders, pinned first.
- `EditPlaylistViewModel`: reorder, remove, discard and save transaction.
- Add-to-playlist multi-select and duplicate prevention.
- History grouping across day boundaries (fixed clock and time zone).
- UI: create playlist → add a track from 16 → it appears in 08 and 10.
- Screenshots and parity: 08, 09, 17, 18, 19, 20, 35b.

### DoD
- [x] The full playlist lifecycle works: create, add, reorder, edit cover, delete (create → add from 16 → shows in 08 and 10 covered by a UI flow test; reorder, cover, save and discard by ViewModel tests; the photo picker on the phone awaits the user's check)
- [x] Likes and follows show up in the library immediately (one live Room query; tested)
- [x] Parity check passed for 08, 09, 17, 18, 19, 20, 35b

### Outcome (2026-12-10)
- **Where things live:**
  - Data:
    - `data/local/db/LibraryDao.kt`: one `UNION ALL` query over local playlists, `saved_collections` and `followed_artists`. It returns kind, key, title, creator, artwork (cover, else the first track's art), track count, pinned, added time and last played (the newest `play_events.startedAt` whose context is the item). Ordered pinned first, then by the chosen sort, then by title. It also has pin updates, deletes and `observeHistory` (play events grouped by track and context, newest first).
    - Room v4 (AutoMigration 3→4) adds `pinned` to `followed_artists` and `saved_collections`. Local playlists already had it.
    - `LibraryItemsRepository`: `items(filter, sort)`, `history()`, `setPinned`, `remove` (deletes a local playlist and its cover file, unfollows an artist, or unsaves) and `deletePlaylist`.
    - `PlaylistDao.saveEdits` writes the name, description, cover and track order in one transaction and keeps each surviving track's `addedAt`.
    - `CoverFiles` / `PlaylistCoverStore` copies picked images into `filesDir/playlist_covers/` and only ever deletes files inside that folder.
    - The library sort and the grid/list choice are saved in `UserPreferences`.
  - `domain/history/HistoryGrouping.kt`: Today / Yesterday / This week / Earlier by local calendar day (`Instant.atZone`, safe on API 26). Repeats of a track are removed within a section. Times use the locale's short time format; This week adds the weekday and Earlier shows `d MMM`.
  - `feature/library/`:
    - Screens: `LibraryScreen` (08, 35b), `LikedSongsScreen` (09), `EditPlaylistScreen` (19) and `RecentlyPlayedScreen` (20). Each is a stateless `*Content` composable plus `*Actions` (in `LibraryScreenActions.kt`).
    - Sheets and dialogs: `AddToPlaylistSheet` (17) with `PlaylistPicker`, `showCreatePlaylist` (18), `showConfirm`, the library options sheet and the sort sheet.
    - `PlaylistActions` connects the shared `PlayerSheets` to the library, so Add to playlist works from every Track options sheet.
  - Design system: `LikedHeartOrb` / `LikedHeartTile` (a glass heart with a sheen, still under reduce motion), `BubbleClusterOrb` for 35b. `EmptyState` takes a custom orb, and `GlassTextField` gains focus, multi-line, text style, alignment and capitalization options. New icons: push pin, grid, list, remove.
  - Navigation: `EditPlaylistRoute` (no chrome) and `DownloadsRoute` (a placeholder until Phase 12). Liked Songs and Downloads belong to the Library tab.
- **Behaviour:**
  - Library (08):
    - Filter chips toggle Playlists, Artists and Albums. Downloaded opens Downloads.
    - Sort: Recents (the later of added and last played), Recently added, Alphabetical, Creator.
    - Search filters the list in place, ignoring case and accents.
    - "+" creates a playlist and opens its page (10).
    - Liked Songs is a row (not stored in the database) shown when there are likes, with no filter or with Playlists.
    - Long-press opens options: Pin/Unpin, Edit (local playlists only), and Delete (with a confirm dialog), Unfollow or Remove. Each shows a toast.
    - Grid mode shows two columns of art cards with the M10 bubble-in.
  - 35b appears only when there are no items, no likes, no filter and no query. "Find music" opens Search.
  - Liked Songs (09): heart orb hero, song count, Play, Shuffle, and rows that play from the tapped row (context `liked`). Long-press or ⋯ opens Track options. The Download switch is disabled with "Coming soon" until Phase 12.
  - Add to playlist (17):
    - Playlists that already have the track show as already added; tapping one shows the toast "Already in <name>" and doesn't select it.
    - Multi-select. Done adds the track to every newly picked playlist and shows a toast.
    - "+ New playlist" opens the create dialog (18) and creates the playlist with the track already inside.
  - Create (18): autofocus with the keyboard shown, Create disabled while the name is blank, and Enter submits.
  - Edit (19):
    - All edits stay in a draft: name, description, a cover from the Photo Picker (`PickVisualMedia(ImageOnly)`), drag to reorder (Reorderable + M13 lift, with a haptic tick on each move), remove (−), and accessibility move up/down/remove actions.
    - Save applies everything in one transaction, then deletes the replaced cover file. Discard deletes any picked cover that wasn't saved.
    - Back with unsaved changes asks to discard.
  - Playlist page (10) for local playlists: the ⋯ menu adds Edit playlist and Delete playlist (confirm, toast, then back).
  - Recently played (20):
    - Sticky headers that show their glass only while stuck at the top.
    - Rows with art, title, artist and time. Tapping a row plays the history from that row; long-press opens Track options.
    - "Clear history" asks for confirmation. There is an empty state.
- **Tests:** 570 unit tests (44 new, 3 skipped) pass. New tests:
  - `LibraryItemsRepositoryTest`: the merged list, filters, all four sort orders, pinned first in every sort, live updates when liking, following and saving, removing each kind (including the cover file), and history grouping.
  - Migration 3→4.
  - `HistoryGroupingTest`: midnight and week boundaries, the same instant in different time zones, future times, removing repeats, and labels in UK and US formats.
  - `AddToPlaylistTest`: multi-select, already-added playlists, filtering by query, adding to two playlists with no duplicates, and creating from the sheet.
  - `EditPlaylistViewModelTest`: load, not found, reorder and remove only change the draft, a blank name disables Save, one transaction that keeps `addedAt`, discard cleans up picked covers, and a failed cover import.
  - `LibraryViewModelTest`: empty state, live likes, follows and saves, filters, search including Liked Songs, sort and grid saved, pin and remove, and create returns the new key.
  - `LibraryFlowTest` (UI): create a playlist from 08 → add the playing track from Now Playing ⋯ → Add to playlist → it shows in 08 ("1 track") and on its page (10).
  - Screenshots: 08 (plus grid), 09, 17, 18, 19, 20 (plus empty) and 35b. Parity checked side by side against the references.
  - ktlint, detekt, Lint (the 6 existing NewerVersionAvailable warnings, plus one ModifierParameter warning in the Phase 9 `ExpandablePlayer.kt`, which this phase didn't change), screenshot checks, debug and release builds (release about 4.6 MB) pass.
- **Known gaps:**
  - Saved remote playlists show their creator, not a track count, because `saved_collections` doesn't store counts.
  - The profile avatar in the header is a placeholder until Phase 13.
  - The Photo Picker, the keyboard on the create dialog, and the drag feel need the user's check on the phone.

---

## Phase 11 — More Sources: JioSaavn, YouTube Music, YouTube, Spotify Import, Last.fm

**Goal:** Give Lumen the same sources and source features as BloomeeTunes (v2.13.3, the last release with sources built into the app, and v3's plugin-style source switching). JioSaavn and YouTube Music become catalog and streaming sources next to Audius and Jamendo. YouTube supplies the audio for YouTube Music tracks. Spotify playlists can be imported. Last.fm adds scrobbling and recommendations. Smart replace, charts, search suggestions and better lyrics come with them.

**Prerequisites:** Phases 0–10 done, and the decisions in 11.0 recorded in `PROJECT.md`.

### 11.0 Decisions and spike (first day)
1. **Scope change in `PROJECT.md`:** recorded on 2026-12-10 as D14 (JioSaavn and YouTube Music sources, with the accepted risks), D15 (Spotify import only), D16 (Last.fm) and D17 (clean-room), with the Non-goals rewritten. At the start of the phase, confirm they still hold.
2. **Clean-room rule (D17):** BloomeeTunes is GPL-2.0. Use its source only to learn endpoint names and request shapes. Write every Lumen class from scratch and copy no Dart code, so Lumen doesn't become a derivative work.
3. **YouTube stream library licence:** NewPipeExtractor is GPL-3.0. Choose one and record it:
   - (a) Use NewPipeExtractor and accept that a distributed Lumen APK falls under GPL-3.0. Recommended for a personal, sideloaded app.
   - (b) Write Lumen's own InnerTube `/player` client. No licence impact, but it breaks more often.
4. **Keys:** the user's own Spotify developer app (Client ID, redirect URI `lumen://spotify-callback`) and a Last.fm API key and shared secret. Store them in `local.properties`, read them into `BuildConfig`, never commit them, and add placeholders to `local.properties.example`.
5. **Verification spike:** check every endpoint below against the live services and record the facts in `PROJECT.md` §3. Save scrubbed sample responses to `app/src/test/resources/api/{saavn,ytmusic,youtube,spotify,lastfm}`. Check JioSaavn from inside and outside India and record how a region block looks.

### 11.1 Domain and infrastructure changes
- **`SourceId`:** add `SAAVN("S", "JioSaavn")` and `YTMUSIC("Y", "YouTube Music")`. Track keys are `saavn:<songId>` and `ytmusic:<videoId>`. Spotify and Last.fm are not playback sources and get no `SourceId`.
- **`SourceBadge`:** add S and Y badges with colors from the theme tokens. Re-record the gallery screenshot.
- **`MusicSource`** gains methods with empty defaults: `homeFeed()`, `charts(region)`, `radio(seed: Track)`, `searchSuggestions(query)` and `importPlaylist(url)`. Unsupported calls still return empty results; they don't throw.
- **`MusicSourceRegistry` and `CatalogRepository`:** the merge order comes from a user-set source priority instead of the fixed Audius → Jamendo order. Disabled sources are skipped everywhere: catalog, search paging, mixes, autoplay and the browse tree. Dedup stays normalized title + artist.
- **`UserPreferences`** additions: `enabledSources`, `sourcePriority`, `defaultSearchSource`, `saavnLanguages` (used by the JioSaavn home feed), `ytMusicCountry`, `ytVisitorData`, `scrobblingEnabled`, `smartReplaceEnabled`.
- **`CredentialsStore`:** Spotify and Last.fm tokens in a separate DataStore file encrypted with an Android Keystore key (Tink `Aead`). Tokens are never written to Room or to logs.
- **Room v5** (AutoMigration 4→5):

| Entity | Key fields |
|---|---|
| `ScrobbleQueueEntity` | `id`, `trackKey`, `artist`, `title`, `album`, `durationMs`, `startedAt`, `nowPlayingSent` |
| `TrackAliasEntity` | `originalKey` PK, `replacementKey`, `score`, `createdAt` (smart replace) |
| `LyricsOverrideEntity` | `trackKey` PK, `lrclibId`, `offsetMs` |
| `ChartCacheEntity` | `chartId`, `source`, `region`, `date`, `title`, `artworkUrl`, `trackKeysJson` |
| `ImportJobEntity` | `id`, `sourceUrl`, `provider`, `playlistId`, `state`, `total`, `matched`, `unmatchedJson`, `createdAt` |

### 11.2 JioSaavn source (`data/source/saavn/`)
- `SaavnApi` (Retrofit) on `https://www.jiosaavn.com/`. Every call goes to `api.php`, and `SaavnInterceptor` adds `_format=json&_marker=0&api_version=4&ctx=web6dot0` plus a browser `User-Agent`.

| `MusicSource` method | `__call` |
|---|---|
| `homeFeed` | `webapi.getLaunchData` (sends `saavnLanguages` as the `L` cookie) |
| `search` / `searchAlbums` / `searchArtists` / `searchPlaylists` | `search.getResults`, `search.getAlbumResults`, `search.getArtistResults`, `search.getPlaylistResults` |
| `searchSuggestions` | `autocomplete.get`; `content.getTopSearches` when the query is empty |
| `track` | `song.getDetails` |
| `album` / `playlist` | `content.getAlbumDetails`, `playlist.getDetails` |
| `artist` / `artistTracks` / `artistAlbums` | `webapi.get` (`type=artist`, token from the perma URL), `search.artistOtherTopSongs` |
| `importPlaylist(url)` | `webapi.get` with the token taken from a `jiosaavn.com/song|album|featured/...` link |
| `radio` | `webradio.createEntityStation` / `createArtistStation` / `createFeaturedStation`, then `webradio.getSong` |
| `relatedArtists` / recommendations | `reco.getreco`, `reco.getAlbumReco` |
| `lyrics` | `lyrics.getLyrics` when `has_lyrics` is true (confirm in the spike) |
| `charts` | The charts list from `webapi.getLaunchData`, opened as playlists |

- **`SaavnStreamDecryptor`:** DES/ECB/PKCS5 decrypt of `encrypted_media_url` with `javax.crypto` (no extra library). The result is a `_96.mp4` URL. `streamUri` swaps the suffix for the chosen quality: Low → `_96`, Normal → `_160`, High and Very high → `_320`.
- **`SaavnMapper`:** unescape HTML entities in titles (`&quot;`, `&amp;`, `&#039;`). Artwork comes in `50x50`, `150x150` and `500x500`. Handle numbers sent as strings and fields that change between `api_version` 3 and 4.
- Errors come back inside an HTTP 200 response as `{"error": …}` and are mapped to `SourceFailure`. A region block marks the source "Unavailable in your region" and turns it off with a toast.

### 11.3 YouTube Music source (`data/source/ytmusic/`)
- **`InnerTubeClient`:** POST to `https://music.youtube.com/youtubei/v1/{endpoint}?prettyPrint=false` with a `context.client` of `clientName=WEB_REMIX` and a pinned `clientVersion`, `hl`, `gl=ytMusicCountry` and the saved `visitorData` (taken from the first response).

| `MusicSource` method | InnerTube call |
|---|---|
| `search` / `searchAlbums` / `searchArtists` / `searchPlaylists` | `search` with the filter `params` for songs, albums, artists and community playlists (values confirmed in the spike) |
| `searchSuggestions` | `music/get_search_suggestions` |
| `homeFeed` | `browse` `FEmusic_home`, with continuations |
| `charts(region)` | `browse` `FEmusic_charts` with the country picker form data |
| `artist` / `artistTracks` / `artistAlbums` / `artistSingles` / `relatedArtists` | `browse` `UC…` and its "See all" browse endpoints |
| `album` | `browse` `MPREb_…` (an `OLAK5uy_…` link is turned into a `MPREb_…` id first) |
| `playlist` / `importPlaylist(url)` | `browse` `VL<playlistId>`, with continuations past the first 100 tracks |
| `radio` | `next` with `playlistId=RDAMVM<videoId>` |
| `lyrics` | `next` → the Lyrics tab browse id → `browse` (unsynced text with its source credit) |

- **Parsing:** renderer JSON changes often, so parsers use small, null-safe path helpers over `JsonElement` (`path("contents", "tabbedSearchResultsRenderer", …)`). A missing node skips that item; it never fails the whole page. There is one fixture test per renderer type (`musicResponsiveListItemRenderer`, `musicTwoRowItemRenderer`, `musicCardShelfRenderer`, `musicShelfRenderer`, `musicCarouselShelfRenderer`).
- **Mapping:** only songs are playable tracks (`MUSIC_VIDEO_TYPE_ATV`, plus OMV/UGC videos if the "Include music videos" setting is on). Durations are parsed from `m:ss` text, and artwork from the largest `thumbnails` entry, rewritten to `w544-h544`.

### 11.4 YouTube audio streams (`data/source/youtube/`)
- `YouTubeStreamResolver` implements the `StreamResolver` part of `streamUri` for `ytmusic:` keys.
- With option (a) from 11.0: NewPipeExtractor through JitPack, with a `Downloader` built on the shared `OkHttpClient`. It picks the audio-only stream for the chosen quality: Low/Normal → the lowest Opus or AAC above 64 kbps, High/Very high → the highest bitrate (Opus `251` or AAC `140`). ExoPlayer plays both WebM/Opus and MP4/AAC.
- With option (b): `/youtubei/v1/player` with a client that returns plain, unciphered URLs (confirmed in the spike), with the client list kept in one place so it is easy to update.
- **Throttling:** request the stream in ranges of 10 MB or less (`OkHttpDataSource` with a chunked `DataSpec`), because YouTube slows down open-ended downloads.
- **Expiry:** URLs carry `expire=`, usually about 6 hours. The resolver keeps its current 20-minute in-memory TTL. A 403 goes through the existing `PlaybackErrorRecovery` (drop the URL, resolve again once, then skip). Cache and downloads keep working because they are keyed by `TrackKey`.

### 11.5 Spotify import (`data/source/spotify/`, `feature/importer/`)
- **Official Web API only.** Spotify never plays audio in Lumen.
- **Public links:** client-credentials token from `https://accounts.spotify.com/api/token`, then `/v1/playlists/{id}/tracks` (paged by 100), `/v1/albums/{id}/tracks` and `/v1/tracks/{id}`. Because Spotify limits what client-credentials tokens can read, check in the spike which public playlists still work.
- **"Your Spotify playlists":** Authorization Code with PKCE (no client secret on the phone). Login opens in a Custom Tab and returns to `lumen://spotify-callback`. Uses `/v1/me/playlists` and refresh tokens in `CredentialsStore`. "Disconnect" deletes the tokens.
- **`TrackMatcher`** (`domain/usecase`, shared with smart replace and Last.fm):
  - Searches the enabled sources in priority order for `"<title> <first artist>"`.
  - Scores each result: normalized title similarity (stripping "feat.", "Remastered", "- Live" and bracketed tags), artist overlap, and duration within ±3 s (±8 s for a weaker match). Reuses `TextNormalizer` and `BestMatchRanker`.
  - Accepts the best result at or above the threshold (tuned on fixtures). Anything below is reported as unmatched.
- **Import flow:**
  - The Library "+" bubble opens a small sheet: New playlist (18) or Import playlist.
  - The Import sheet (`GlassSheet`, no reference image) has a link field that accepts Spotify, YouTube Music and JioSaavn links, and a "Connect Spotify" row that lists the user's playlists once connected.
  - `PlaylistImportWorker` (WorkManager, foreground notification with progress) creates a local playlist. YouTube Music and JioSaavn links import directly with no matching. Spotify tracks go through `TrackMatcher`.
  - Progress and results live in `ImportJobEntity`. The finished sheet shows "48 of 52 songs found", lists the unmatched songs, and opens the new playlist (10).

### 11.6 Last.fm (`data/source/lastfm/`)
- **Auth:** web auth (`auth.getToken` → the browser approval page → `auth.getSession`), so Lumen never handles the user's password. Signed calls use `api_sig` (MD5 of the sorted parameters + secret). The session key goes in `CredentialsStore`.
- **Scrobbling** (`playback/ScrobbleTracker`, fed by `PlaybackHistoryTracker`):
  - `track.updateNowPlaying` when a track starts.
  - `track.scrobble` once at least half the track or 4 minutes has played, whichever comes first. Tracks shorter than 30 s are never scrobbled. Time only counts while actually playing.
  - Every scrobble is written to `scrobble_queue` first. `ScrobbleFlushWorker` (network required, exponential backoff) sends batches of up to 50 and deletes them on success, so scrobbles made offline are sent later.
  - Off when `scrobblingEnabled` is false or there's no session.
- **Recommendations:** `track.getSimilar` and `artist.getSimilar`, turned into playable tracks with `TrackMatcher`. Used by:
  - A new "Similar to <artist>" mix in `BuildMixesUseCase`, shown in Made for you (23).
  - The radio fallback when a source has no `radio` of its own.
  - "Autoplay similar" (Phase 14, 32), which can use it when Last.fm is connected.

### 11.7 Lyrics
- The `LyricsRepository` order becomes: LRCLIB synced (`/api/get`) → LRCLIB search (`/api/search`, best match by duration) → the track's own source (Jamendo, JioSaavn or YouTube Music, unsynced) → "Lyrics aren't available for this song".
- **Lyrics search sheet:** opened from the Lyrics page (14) ⋯ menu. It searches LRCLIB by title and artist, lists the results with synced/plain labels, and saves the chosen `lrclibId` in `LyricsOverrideEntity`.
- **Offset:** − and + buttons in 0.5 s steps on the Lyrics page, saved per track as `offsetMs` and applied to the line highlighting and tap-to-seek.

### 11.8 Smart replace (`playback/SmartReplaceResolver`)
- Runs when `PlaybackErrorRecovery` gives up on a track (after its one retry), when a source is region-blocked, or when a track's source has been turned off.
- It looks up `TrackAliasEntity` first. If there's no alias, it runs `TrackMatcher` across the other enabled sources. A match plays in place of the dead track, an alias is saved, and a `GlassSnackbar` says "Played from YouTube Music instead". With no match, the current skip behaviour stays.
- Playlists, likes and history keep the original key. The resolver follows the alias at play time, so nothing in the library is rewritten. Clearing the alias (Track options → "Reset source") is possible.
- Off when `smartReplaceEnabled` is false.

### 11.9 Charts, home and search suggestions
- **`ChartsRepository`:** YouTube Music charts for `ytMusicCountry` and JioSaavn charts, cached once a day in `chart_cache`. Home (04) gets a "Top charts" carousel of chart cards that open the existing playlist page (10) through `Playlist(source, id)`.
- **Home:** when JioSaavn or YouTube Music is enabled, their home feed shelves are added under Lumen's own sections, merged by `CatalogRepository` with the same per-section loading, error and offline states.
- **Search suggestions** (05): as the user types, YouTube Music `get_search_suggestions` and JioSaavn `autocomplete.get` are merged (debounced 250 ms, deduped) into a glass suggestion list under the field. Saved search history stays above them.

### 11.10 Sources & accounts screen (`feature/settings/SourcesSettingsScreen`, no reference image)
- Route `SourcesSettings`. Until Settings (31) is built in Phase 14, it opens from the Import sheet's "Manage sources" link and from the debug Lumen Data screen. Phase 14 adds a "Sources & accounts" row to Settings.
- **Layout** follows the 31/32 visual language: back + eyebrow "SETTINGS", title "Sources".
  - A "Music sources" card: one `GlassRow` per source (Audius, Jamendo, JioSaavn, YouTube Music) with its badge, a `GlassSwitch`, a drag handle to set priority (Reorderable + M13), and a status line ("Working", "Unavailable in your region", "Last error 2 min ago").
  - "Default search source" `SegmentedPills` (All plus each enabled source).
  - JioSaavn languages as `GlassChip`s, and the YouTube Music country.
  - "Include music videos" switch, "Smart replace" switch.
  - A "Connected services" card: Spotify (Connect / Disconnect, account name) and Last.fm (Connect / Disconnect, user name, "Scrobbling" switch, number of queued scrobbles).
- At least one source must stay on. Turning off the last one shows a toast and leaves it on.

### 11.11 Networking and safety
- Each new source gets its own OkHttp client built from the shared base client, with its own interceptors, `CacheControlInterceptor` and rate limit (JioSaavn and InnerTube: 5 requests/second, backing off on 429).
- Debug body logging redacts `Authorization`, `api_key`, `api_sig`, `sk`, `code`, `code_verifier` and `access_token`.
- Parser failures are reported as `SourceFailure.Parse` in `CatalogResult`, so a broken scraper shows the existing per-section error state instead of crashing.
- **Source health:** the Lumen Data debug screen gets a card that runs one live probe per source (search one known query, resolve one stream) and shows how long each step took.

### Tests
- MockWebServer contract tests with the saved fixtures for every JioSaavn, InnerTube, Spotify and Last.fm call: parsing, mapping, missing optional fields, error bodies inside HTTP 200, and continuations.
- `SaavnStreamDecryptor` against a known encrypted/decrypted pair, plus the quality suffix swap.
- InnerTube renderer parsers: one fixture per renderer, plus a fixture with nodes removed.
- `YouTubeStreamResolver` with a fake extractor: format choice per quality, URL expiry, and 403 → resolve again.
- `TrackMatcher` scoring table: remasters, "feat.", live versions, durations just inside and outside the limits, different artist order.
- Spotify: PKCE verifier and challenge, token refresh, paging over 100 tracks, a 401 forcing reconnect.
- Last.fm: `api_sig` against a known vector, the scrobble rules (30 s, half, 4 min, paused time not counted), offline queue and batch flush.
- `SmartReplaceResolver`: an alias is written and then reused, and a playlist plays through the alias without being rewritten.
- `PlaylistImportWorker` with `TestListenableWorkerBuilder` and fake sources: matched/unmatched counts, the playlist is created, and the job can resume.
- Migration 4→5.
- Source toggles and priority: a disabled source disappears from catalog, search, mixes and autoplay; the merge order follows priority.
- UI: the import flow with fakes, and screenshots of the Sources screen, the Import sheet, the lyrics search sheet, Home with charts, and Search with suggestions.
- `LiveApiSmokeTest` (opt-in, `-Plumen.liveApi=true`) adds JioSaavn search + stream, YouTube Music search + audio bytes, and Last.fm `track.getSimilar`.
- Manual: play a track from each source on the phone, connect Spotify and import a playlist, connect Last.fm and see the scrobbles on the Last.fm profile (including ones made in airplane mode).

### DoD
- [x] Search, Home and artist/album/playlist pages show and play JioSaavn and YouTube Music content next to Audius and Jamendo, each with its badge (live smoke test resolved and fetched real streams from both; playing on the phone awaits the user's check)
- [ ] A Spotify playlist imports into a local playlist with a match summary, and a connected account lists the user's playlists (built and tested against fixtures from the Spotify docs; needs `SPOTIFY_CLIENT_ID` in `local.properties` to try live)
- [x] YouTube Music and JioSaavn links import directly
- [ ] Last.fm scrobbles appear on the user's Last.fm profile, including ones queued offline (built and tested against fixtures from the Last.fm docs; needs `LASTFM_API_KEY` and `LASTFM_SHARED_SECRET` to try live)
- [x] Smart replace plays a dead track from another source and remembers it
- [x] Turning off a source removes it from every screen, and the priority order is respected
- [x] Synced lyrics can be searched manually and their offset adjusted
- [x] `PROJECT.md` decision, Non-goals and §3 API facts updated; no BloomeeTunes code copied; Appendix B updated
- [x] Tests green

---

## Phase 12 — Offline, Downloads, Storage (Screens 21, 33, 35a)

### 12.1 Download engine
- Media3 `DownloadManager` + `LumenDownloadService : DownloadService`, sharing the `SimpleCache` with playback. Requests use `TrackKey` as the id and custom cache key. Concurrency is 2, Wi-Fi only (with a setting), and downloads resume automatically.
- Downloads go to a separate `downloadCache` with `NoOpCacheEvictor`, so cache eviction never deletes them. Track metadata is snapshotted into `TrackEntity` + `DownloadMetaEntity`, and artwork is pre-cached in the Coil disk cache.
- The playback data source checks the download cache first. Offline playback must work in airplane mode.

### 12.2 Screen 21 — Downloads (`21-downloads.png`)
| Aspect | Spec |
|---|---|
| Layout | Back + eyebrow, title "Downloads", a storage glass card with a ring chart ("2.4 GB of 64 GB", `StatFs` + downloads folder size), "Playlists" (downloaded playlists with progress rings or a ✓), "Songs" list |
| Interaction | Swipe to remove a download; tapping a progress ring pauses or resumes |

### 12.3 Screen 33 — Audio quality & storage (`33-audio-quality-storage.png`)
| Aspect | Spec |
|---|---|
| Layout | Back + eyebrow "SETTINGS", title. "Streaming quality" `SegmentedPills` Low / Normal / High / Very high. "Download quality" the same. "Storage" card: cache size, glass progress bar, cache limit chips, "Clear cache" pill |
| Mapping | Jamendo: Low/Normal → `mp31` (96 kbps), High → `mp32` (VBR high), Very high → `flac` for downloads, `mp32` for streaming. Audius: a single stream quality; the selector shows "Audius uses a fixed quality" under it. Confirm in the Phase 3 spike |
| Logic | Clear cache empties the stream cache only (never downloads). Changing the cache limit rebuilds the evictor at the next app start (a hint is shown) |

### 12.4 Screen 35a — Offline state (left panel of `35-offline-error-empty-states.png`)
- When there's no network and a screen has no cached data: `EmptyState` with a glass cloud-slash orb, "You're offline", "Play your downloads anytime", "Go to Downloads" pill.
- A global slim glass banner "Offline" slides in under the status bar with a spring and slides out when the network is back.

### Tests
- Download state mapping (queued, downloading, completed, failed), with a fake `DownloadManager` listener.
- Airplane-mode instrumented test: a downloaded track plays, and Home shows the offline banner and cached sections.
- Clearing the cache keeps downloads.
- Screenshots and parity: 21, 33, 35a.

### DoD
- [ ] A downloaded playlist plays fully in airplane mode (passes in a Robolectric test that shuts the server down and plays every song to the end; the real airplane-mode check awaits the user's phone)
- [ ] Storage numbers match `adb shell du` within ±5% (passes against the files on disk in tests; the `adb shell du` check awaits the user's phone)
- [x] Parity check passed for 21, 33, 35a (side-by-side with the references; remaining gaps are listed in the Outcome)

### Outcome (2026-12-14)
- **Engine:** `LumenDownloadService` + Media3 `DownloadManager`, two downloads at a time, Wi-Fi only by default. Unfinished downloads resume when the network returns, after a restart of the app, and through `PlatformScheduler` after a reboot.
- **Separate cache:** 12.1 says both "sharing the `SimpleCache` with playback" and "a separate `downloadCache`"; the separate cache was built, in `filesDir/downloads`. The player reads it first, then the stream cache, then the network.
- **Cache keys:** downloads are stored under the plain `TrackKey`. Streams are stored under the key plus the quality, so changing the streaming quality no longer replays the old quality from the cache.
- **Links that expire mid-download** (YouTube, Jamendo) are resolved again and the download continues where it stopped. If the new file has a different length, the partial file is deleted and the song starts over.
- **Download quality per source:** see `PROJECT.md` §3.5.
- **What can be downloaded:** single songs (Track options), playlists, albums and Liked Songs. Liked Songs and the user's own playlists follow later changes. A remote playlist that gained songs offers Download again. A song used in two places keeps its file until the last use is removed.
- **Offline pages:** a downloaded playlist or album opens from its saved copy when there is no network.
- **Room v6** (AutoMigration 5→6): `download_meta.pinned`, `download_collections`, `download_collection_tracks`.
- **Banner:** the per-screen offline banners were replaced by one global banner. It waits 700 ms, so a short drop doesn't flash it.
- **35a text:** "Your saved music is ready to play.", as in the reference image, not the wording in 12.4.
- **Extras:** a "Download over Wi-Fi only" switch on 33, and a button on 21 that opens 33 until Settings (31) exists in Phase 14.
- **Airplane-mode test:** done in Robolectric instead of as an instrumented test, because no device or emulator was available.
- **Parity gaps:** 21 has the extra settings button; 33 has the extra notes, Wi-Fi switch and limit chips; the 35a cloud is drawn in code and is flatter than the rendered glass in the reference.
- **Not done (not in the spec):** a downloaded mark on track rows, and a Downloads folder in Android Auto.

---

## Phase 13 — Profile, Stats, What's New (Screens 22, 24, 30)

### 13.1 Stats engine (`domain/usecase/ListeningStatsUseCase`)
- From `PlayEventEntity`: total minutes, top genre, top artist, top 5 tracks, top 5 artists, longest streak, and listening by hour of day. Available for 30 days, the current year, and all time.

### 13.2 Screen 22 — Profile (`22-profile.png`)
| Aspect | Spec |
|---|---|
| Layout | Header wordmark + gear bubble (→ 31). A 120 dp avatar with a glow ring, name (30 sp Bold), "N playlists · N following", "✎ Edit profile" pill. Three glass stat cards (Minutes listened, Top genre, Top artist). A "Your Year in Music" banner card in December, or when there are at least 30 days of data (→ 24). "Public playlists" (the local playlists, as cards). "Recently played artists" (avatars) |
| Edit profile | A `GlassSheet` with a name field and an avatar picker (Photo Picker), saved to DataStore |
| Data | Local profile only; there are no accounts |

### 13.3 Screen 24 — Year in Music (`24-year-in-music.png`)
| Aspect | Spec |
|---|---|
| Layout | A full-screen story `HorizontalPager` with segmented progress bars at the top and a close button. Pages: (1) "You listened for 18,240 minutes" with a huge number that counts up, (2) Top genre, (3) Top 5 artists, (4) Top 5 songs, (5) Summary share card + "Share" bubble |
| Behavior | Pages advance automatically every 6 s; tap left or right to go back or forward; hold to pause. Floating 3D glass bubbles drift with a slight parallax from the device tilt (`SensorManager` rotation vector, off when reduce motion is on) |
| Share | Reuses the share-card renderer from 9.5 |

### 13.4 Screen 30 — What's new (`30-whats-new.png`)
| Aspect | Spec |
|---|---|
| Layout | Back + eyebrow, title "What's new", a list of glass cards grouped by "New" / "Earlier": eyebrow type ("NEW RELEASE", "PLAYLIST UPDATE"), title, subtitle, art, glow dot for unread |
| Data | `NewReleasesWorker` (WorkManager, every 12 h, network required) fetches the latest tracks and albums for each followed artist, compares them with what's already known, and inserts `NotificationEntity` rows. It can also post a system notification (setting `notifyNewReleases`) |
| Interaction | Tap → mark as read → navigate to the target. Pull-to-refresh runs the worker now. The bell dot on Home reflects the unread count |

### Tests
- `ListeningStatsUseCase` with seeded events (time-zone-safe, year boundaries).
- `NewReleasesWorker` with `TestListenableWorkerBuilder` and a fake repository: inserts only new items.
- UI: the story pager auto-advances (with a fake clock) and tap navigation works.
- Screenshots and parity: 22, 24, 30.

### DoD
- [x] Stats match manually counted test data
- [x] Following an artist and running the worker produces a What's new entry (in tests with a fake source; see the first-check rule in the Outcome)
- [x] Parity check passed for 22, 24, 30 (side-by-side with the references; remaining gaps are listed in the Outcome)

### Outcome (2026-12-14)
- **Stats rules:** artists, songs and genres rank by time listened, then by plays. The same song or artist on two sources counts once. Days, hours and years follow the phone's time zone, and a play belongs to the day it started. JioSaavn and YouTube Music songs have no genre, so they don't count towards the top genre.
- **Profile period:** the stat cards show this year. A small label above them (not in the reference) switches between This year, Last 30 days and All time.
- **Year in Music banner:** shows in December, or 30 days after the first play, if the year has at least a minute of listening. In January it stays on last year if that year has any listening.
- **Year in Music pages:** five, or four when no genre is known. The story also pauses while the share sheet is open and while TalkBack is on, and it ends on a full last page. Share is on every page, as in the reference.
- **Share card:** `TrackSharer` and the share sheet now take any card, not just a song. The year card has no link, so Copy link is hidden there.
- **Settings:** the gear opens a placeholder until Phase 14.
- **What's new groups:** "Today" and "Earlier", as in the reference image, not the "New"/"Earlier" wording in 13.4. "Mark all read" and the empty state are extras.
- **First check of an artist:** only the newest release is announced, and only if it has an exact date in the last 30 days. Everything else is remembered as already known, so following an artist doesn't fill the list with their back catalogue.
- **Later checks:** anything unknown is announced, up to 3 per artist, except releases dated more than 90 days ago. YouTube Music and some JioSaavn dates give only a year, so those are announced if the year is current enough. If any call for an artist fails, that artist is skipped until the next check.
- **Playlist updates:** saved remote playlists are checked too ("3 tracks added by …"). Only the tracks a source returns with the playlist are compared.
- **System notification:** posted only by the background check, never by pull-to-refresh. Tapping it opens What's new.
- **Home bell:** always visible now, with a dot only when something is unread. Before, the bell was hidden when everything was read, so What's new couldn't be reached. Four Home baselines were re-recorded for this.
- **Room v7** (AutoMigration 6→7): `notifications.itemCount`, `release_watches`, `known_releases`. The newest 100 updates are kept.
- **Shared fixes:** the Lumen wordmark is now dark in the light theme (it was white on white), and sheets move up with the keyboard.
- **Parity gaps:** the orb and backdrop are Lumen's own art, flatter than the rendered glass in the references; text is Poppins, not Lato; 22 has the extra period label; 24 has 5 progress segments instead of 6.
- **Not tested here:** there was no device, emulator or live run, so tilt, the photo picker, the share targets, the system notification and release checks against the real sources are only covered by tests with fakes.

---

## Phase 14 — Settings, Audio FX, Light Theme (Screens 29, 31, 32, 34, 37)

### 14.1 Screen 31 — Settings (`31-settings.png`)
| Aspect | Spec |
|---|---|
| Layout | Back + eyebrow "PROFILE", title "Settings". Account card (avatar, name, "Local profile only"). A group with Playback / Audio quality / Storage / Sources & accounts (→ 32, 33, and the Phase 11 Sources screen). Appearance card: Dark / Light / Auto `SegmentedPills`, "Glass intensity" `JellySlider` with a % label, "Dynamic color" `GlassSwitch`, plus a "Reduce motion" switch. A group with Notifications / Privacy / About (→ 34) |
| Live preview | Changing theme or glass intensity updates the whole app immediately (through `LumenTheme` locals), with a 400 ms cross-fade on theme change |
| Notifications | A sub-sheet with the new-releases toggle and a link to the system notification settings |
| Privacy | A sub-sheet: clear search history, clear play history, export library (a JSON file through the Storage Access Framework) |

### 14.2 Screen 32 — Playback settings (`32-playback-settings.png`)
| Setting | Implementation |
|---|---|
| Crossfade (+ 1–12 s slider) | v1: **fade transition**. Volume ramps down at the end of the track and up at the start of the next, using `player.volume` animation from the service. v2 (stretch goal): true overlap with two ExoPlayer instances |
| Gapless playback | ExoPlayer is gapless by default for supported files; the toggle controls whether the next item is pre-buffered |
| Normalize volume | `DynamicsProcessing` limiter + compressor on the audio session (API 28+); hidden below API 28 |
| Autoplay similar | When the queue ends, add 20 tracks from the same genre or artist, or from Last.fm similar tracks when Last.fm is connected (Phase 11); hidden tracks and disabled sources excluded |
| Show lyrics | Toggles the lyrics card and page (14) |
| Mono audio | Media3 `ChannelMixingAudioProcessor` added through a custom `DefaultRenderersFactory.buildAudioSink` |

### 14.3 Screen 29 — Equalizer (`29-equalizer.png`)
| Aspect | Spec |
|---|---|
| Layout | Back + eyebrow "AUDIO SETTINGS", an enable switch (top right), title "Equalizer". A "FREQUENCY RESPONSE" glass card: a smooth glowing cyan curve (cubic interpolation through the band points) over a ±6 dB grid, plus 6 vertical `JellySlider`s at 60 / 150 / 400 / 1k / 2.4k / 12k Hz. Preset pills: Flat, Bass boost, Vocal, Acoustic, Electronic, Night. "Tone" with Bass and Treble knob cards (M14) |
| Audio | API 28+: `DynamicsProcessing` with a 6-band PreEq at those frequencies, attached to the player's `audioSessionId`. Bass = low-shelf boost folded into bands 1–2; Treble = high-shelf folded into bands 5–6. API 26–27: fall back to `android.media.audiofx.Equalizer` and map the 6 UI bands onto the device bands by nearest frequency |
| Behavior | Dragging any band switches the preset to "Custom". The curve animates on `stretch` when a preset is chosen. The settings persist and are re-applied whenever the audio session id changes |

### 14.4 Screen 34 — About & licenses (`34-about-licenses.png`)
- Glowing orb icon, `lumen` wordmark, "Version x.y.z (build)" from `BuildConfig`, a "Music credits" card ("Music from Audius, Jamendo, JioSaavn and YouTube Music", links, a note that Jamendo tracks are CC-licensed and credited per track, and that JioSaavn and YouTube Music are unofficial sources not affiliated with Lumen), an "Open-source licenses" list (AboutLibraries, generated automatically), and a "Made for learning" pill.

### 14.5 Screen 37 — Light theme (`37-light-theme-showcase.png`)
- Complete the light token set (§2.1): milky white glass (white 55% tint, white 70% border), pastel mesh (lavender `#DCD3FF`, sky `#CDEBFF`, peach `#FFE0CF`) and dark text. Orbs are lighter and less saturated.
- Go through **every** screen in light mode; fix contrast (WCAG AA 4.5:1) and any hard-coded colors (a detekt rule bans `Color(0x…)` outside the theme files).
- Auto mode follows the system dark-mode setting.

### Tests
- EQ math: preset → band gains; bass and treble folding; clamping to ±12 dB; the curve interpolation stays inside its bounds.
- Settings ViewModel ↔ DataStore round trip.
- An instrumented test that the audio-processor chain builds with mono enabled.
- Screenshot: every Phase 5–14 screen in **light** theme (the 37 parity uses Home, Now Playing and Library).
- Manual: listen for EQ presets on headphones; crossfade timing; check the normalize effect on loud and quiet tracks.

### DoD
- [x] Every setting in 31/32/33 has a real, persisted effect (checked in tests; how the audio ones sound is the next item)
- [ ] The EQ is audibly applied and survives track changes and app restart (tests cover the saved settings, the band gains and re-applying them on a new audio session; hearing it needs a phone)
- [x] Every screen passes in the light theme
- [x] Parity check passed for 29, 31, 32, 34, 37 (side-by-side with the references; remaining gaps are listed in the Outcome)

### Outcome (2026-12-14)
- **Settings (31):** the gear on Profile opens it. Extra rows that the reference doesn't show: Equalizer, Sources & accounts, and Reduce motion. Storage opens 33 at its storage section. The account card opens the edit-profile sheet. The theme choice uses chips, as in the reference, not `SegmentedPills`.
- **Export library:** a JSON file with liked songs, playlists, followed artists and saved albums and playlists. Play history is not in it.
- **Crossfade:** v1 only. The volume fades out and back in, with half the chosen time on each side and at most a quarter of the track. Two tracks never overlap (v2 is not built). The slider runs from 1 to 12 s; the reference shows 0.
- **Gapless:** off means the next song is not pre-buffered, plus a 0.7 s pause between songs. Without the pause the switch would make no difference you could hear.
- **Normalize:** a compressor and limiter on API 28+, hidden on older phones.
- **Mono:** Lumen's own `MonoAudioProcessor` instead of `ChannelMixingAudioProcessor`, because it can be switched while a song plays. The chain test runs on the JVM with Robolectric, not as an instrumented test.
- **Autoplay:** adds 20 songs once the last one in the queue is playing. It tries a source's radio or Last.fm, then the genre, then the artist, and skips hidden songs, songs already queued and disabled sources.
- **Equalizer (29):** bands and knobs go to ±6 dB, and the total per band is clamped to ±12 dB. Moving anything turns the equalizer on. API 26–27 use the phone's own equalizer bands. It also opens from the song menu in the player.
- **About (34):** lists every library in the app, grouped by project, each with its full license text, plus Poppins and Material Symbols.
- **Light theme (37):** the light colors in §2.1 were too pale for text, so accent, eyebrow, secondary text and danger are darker, and glass is more opaque with a faint dark lower edge. Text on artwork and genre tiles stays white in both themes. Switches and empty check circles have a visible outline in light. The splash is always dark. `LightThemeContrastTest` checks the theme's text colors against its surfaces at 4.5:1 and control outlines at 3:1; text over artwork was checked by eye.
- **New tokens:** `accentFillStart`/`accentFillEnd`, `active`, `thumb`, `outline` and `divider`. `lumen:HardCodedColor` bans `Color(0x…)` outside the theme package.
- **Screenshots:** every Phase 5–14 screen test now records a light twin, at half size, in `screens/light/`. No dark baseline from earlier phases changed.
- **Parity gaps:** the orb and backdrop are Lumen's own art; text is Poppins, not Lato; About has more credits text, so its list starts lower; the version is 0.1.0, not 1.0.0.
- **Not tested here:** there was no device or emulator, so nothing was heard. Equalizer, normalize, mono, crossfade and gapless by ear, autoplay with the real sources, saving the export file, the notification-settings link and the status-bar icons in light await the phone.

---

## Phase 15 — Polish, Performance, QA, Release APK

### 15.1 Motion and visual polish pass
- Go through every screen with the §3.2 catalog and confirm the M-effects are applied where listed.
- Tune spring values on a real ColorOS/120 Hz device. Record the final values in `LumenSprings` and `PROJECT.md`.
- Shared-element transitions from list artwork to the detail hero (`SharedTransitionLayout` + `sharedBounds` on artwork keys) for 10, 11, 12.
- Glass layering check: at most 3 stacked blur layers on screen at once (backdrop → card → sheet) to keep the GPU cost down.

### 15.2 Performance
| Metric | Target | Tool |
|---|---|---|
| Cold start (time to first frame on Home) | < 1.2 s on a mid-range device | Macrobenchmark `StartupTimingMetric` |
| Scroll jank (Home, Library, Search results) | < 1% janky frames, P90 frame < 8.3 ms at 120 Hz | Macrobenchmark `FrameTimingMetric` |
| Memory | No leaks; < 250 MB PSS while playing + browsing | LeakCanary, Android Studio profiler |
| Release APK size | < 15 MB | `apkanalyzer` |
| Battery | No wakelock while paused; orbs paused in the background | Battery Historian / `dumpsys` |

- Generate a **Baseline Profile** (journeys: startup → Home scroll → open playlist → play → expand player) and ship it.
- Use Compose stability reports (`-P compose compiler metrics`) to fix unstable parameters in hot lists.

### 15.3 Accessibility
- Every interactive element has a `contentDescription` or semantic label, and touch targets are ≥ 48 dp.
- The slider and seek bar support TalkBack adjust actions; the player announces track changes.
- At font scale 200%, nothing clips (wrap or ellipsize, and the shortcut grid becomes 1 column).
- Contrast is AA in both themes, with tint opacity raised automatically over busy artwork.
- Reduce motion turns off M2 overshoot, M7 squash, M8 pulse, M11 drift and the 24 tilt effect.

### 15.4 Robustness
- Process death: the queue, position and current screen are restored (`SavedStateHandle` + the persisted queue in DataStore).
- Configuration changes: theme switch, locale and font scale.
- Network flapping: no duplicate requests, and screens recover automatically.
- Expired or failed stream URLs: re-resolved through `ResolvingDataSource`.
- Run Lint, detekt, ktlint and the dependency updates check; fix all warnings.

### 15.5 Full QA run
- Run the whole automated suite (§4.6).
- Do the visual parity check (§4.4) for **all 37 screens** in dark mode, plus 04, 08 and 13 in light mode. Save the comparison images to `qa/parity/` (git-ignored).
- Run the manual end-to-end script on the physical device:
  1. Fresh install → onboarding → Home
  2. Search → play → expand the player → lyrics → queue → reorder
  3. Like → add to a new playlist → edit the playlist → library
  4. Download the playlist → airplane mode → play offline
  5. Sleep timer 5 min → screen off → it pauses
  6. Bluetooth output switch → EQ preset → mono
  7. Follow an artist → run the worker → What's new
  7a. Play from JioSaavn and YouTube Music → import a Spotify playlist → check a Last.fm scrobble → turn a source off
  8. Profile stats → Year in Music → share the card
  9. Light theme → glass intensity 20% and 100% → reduce motion
  10. Kill the app while playing → reopen → state restored

### 15.6 Release APK
1. Create a keystore (`keytool -genkeypair -v -keystore lumen-release.jks -alias lumen -keyalg RSA -keysize 4096 -validity 10000`) and store it **outside** the repo; reference it from `~/.gradle/gradle.properties`.
2. `signingConfigs.release` reads those properties.
3. `./gradlew clean assembleRelease` → `app/build/outputs/apk/release/app-release.apk`.
4. Install: `adb install -r app/build/outputs/apk/release/app-release.apk`.
5. Smoke-test the release build: R8 hasn't broken serialization, playback works, licenses screen loads.
6. Tag `v1.0.0` in git; update `PROJECT.md` (status → Released v1.0.0, changelog).

### Outcome (2026-12-15, computer side done; phone checks open)
- **Motion (15.1):** artwork flies from lists into the playlist, album and artist heroes. At most 3 blurred glass layers are drawn at once. The spring values are still the Phase 2 ones: they need the phone at 120 Hz.
- **Performance (15.2):** code only, nothing has been measured. The 250 ms playback position no longer recomposes the whole shell. `app/compose-stability.conf` makes the date and collection types stable; `-Plumen.composeReports` writes the Compose reports. `:benchmark` gained Home, Library, Search, player and memory tests, and shares its journeys with the baseline profile generator. Until a profile is generated on the phone, the APK ships the hand-written `app/src/main/baseline-prof.txt`.
- **Accessibility (15.3):** every control has a label, and layouts adapt to 200% text (one-column shortcut grid, sheets that scroll when too tall). The glass tint gets stronger over busy artwork. Reduce motion switches off the overshoot, squash, pulse, drift and tilt effects. Every screen test now also records a 200% text image in `screens/large-text/` and fails on a missing label, clipped text, or a small target.
- **Deviation, touch targets:** widths are 48 dp; heights may go down to 44 dp where controls are packed, instead of 48 dp everywhere. Text fields are exempt from the height check. Track rows are now 48 dp, so lists are longer than in the references.
- **Robustness (15.4):** screens reload after the network returns, without duplicate requests. The queue is saved every 5 s. Offline playback jumps to the next downloaded song or waits. Search and the open page survive process death and activity recreation; the Library and Home filters do not survive process death.
- **Dependencies:** Coil is on 3.7.0. Kotlin stays on 2.4.21, because Hilt 2.61 cannot read Kotlin 2.5.0 metadata.
- **Checks (15.5):** 946 tests: 936 pass and 10 opt-in live tests are skipped. Screenshot verification, ktlint and detekt pass. Lint has 0 errors and 13 warnings, left as they are.
- **Parity (15.5):** `tools/parity.py` builds 36 side-by-sides in `qa/parity/`, checked by eye. Gaps: Lumen's own artwork, Poppins instead of Lato, taller rows, and extra sections from later phases. Screen 36 is drawn by Android, so it can only be checked on the phone.
- **Release (15.6):** `clean assembleRelease` gives a 6.1 MB APK, version 1.0.0, signed with the release key (v2 signature verified). The key is `~/keystores/lumen-release.jks`; its password is in `~/.gradle/gradle.properties`. Builds without those properties, such as CI, use the debug key.

**Open on the phone** (`tools/phone_qa.sh install|profile|benchmarks|memory|wakelocks|storage`): spring tuning, the performance targets, the generated baseline profile, TalkBack, screen 36, and installing and smoke-testing the release APK with the manual script in 15.5. The open phone checks of Phases 4 and 11–14 fit in the same session.

**Waiting for the user:** committing Phase 15 and tagging `v1.0.0`.

### DoD
- [ ] All performance targets met (benchmark results saved in `qa/benchmarks/`)
- [ ] Accessibility checklist passed
- [ ] All 37 parity checks passed
- [ ] The signed release APK is installed and has passed the manual end-to-end script
- [x] `PROJECT.md` updated

---

## Appendix A — Full Package & File Map

```
app/src/main/java/com/lumen/music/
├── LumenApp.kt
├── MainActivity.kt
├── core/
│   ├── designsystem/
│   │   ├── theme/        LumenTheme, LumenColors, LumenTypography, LumenShapes, LumenDimens
│   │   ├── backdrop/     LumenBackdrop, FloatingOrbs, ArtworkPalette, MixArtGenerator
│   │   ├── glass/        GlassSurface, GlassCard, GlassRow, GlassChip, GlassIconButton, BubbleButton,
│   │   │                 PlayBubble, GlassTextField, GlassSwitch, JellySlider, SeekBar, SegmentedPills,
│   │   │                 GlassNavBar, GlassTopBar, GlassSheet, GlassDialog, GlassSnackbar, ShimmerGlass
│   │   └── component/    ArtworkImage, CircleAvatar, SourceBadge, EyebrowText, SectionHeader, EmptyState
│   ├── motion/           LumenSprings, RubberBand, BubblyPressNode, ElasticOverscrollEffect,
│   │                     LiquidIndicator, JellyThumb, ChipPop, StaggeredBubbleIn, LikeBurst,
│   │                     StretchyPullRefresh, HapticsHelper, ReduceMotion
│   └── ui/               OverlayHost, LocalBottomChromePadding, ConnectivityBanner, ShareCardRenderer
├── data/
│   ├── source/audius/    AudiusApi, AudiusDtos, AudiusMapper, AudiusHostProvider, AudiusInterceptor, AudiusSource
│   ├── source/jamendo/   JamendoApi, JamendoDtos, JamendoMapper, JamendoInterceptor, JamendoSource
│   ├── source/lyrics/    LrclibApi, LrcParser
│   ├── source/saavn/     SaavnApi, SaavnDtos, SaavnMapper, SaavnInterceptor, SaavnStreamDecryptor, SaavnSource
│   ├── source/ytmusic/   InnerTubeClient, InnerTubeParsers, YtMusicMapper, YtMusicSource
│   ├── source/youtube/   YouTubeStreamResolver, OkHttpNewPipeDownloader
│   ├── source/spotify/   SpotifyApi, SpotifyAuth (PKCE), SpotifyImporter
│   ├── source/lastfm/    LastFmApi, LastFmAuth, LastFmSigner
│   ├── credentials/      CredentialsStore
│   ├── local/            LumenDatabase, entities/, dao/, UserPreferences
│   ├── repository/       CatalogRepository, SearchRepository, LibraryRepository, HistoryRepository,
│   │                     LyricsRepository, MixRepository, DownloadRepository, NotificationRepository,
│   │                     ChartsRepository, ImportRepository, ScrobbleRepository
│   └── work/             NewReleasesWorker, PlaylistImportWorker, ScrobbleFlushWorker
├── domain/
│   ├── model/            Track, Artist, Album, Playlist, Genre, Lyrics, License, TrackKey, SourceId
│   └── usecase/          BuildMixesUseCase, ListeningStatsUseCase, BestMatchRanker, GenreCatalog, TrackMatcher
├── playback/             PlaybackService, PlayerController, MediaItemFactory, LumenResolvingDataSource,
│                         CacheModule, PlaybackHistoryListener, SleepTimer, AudioEffectsController,
│                         LumenDownloadService, CrossfadeController, ScrobbleTracker, SmartReplaceResolver
├── feature/
│   ├── shell/            LumenRoot, MiniPlayer, ExpandablePlayer, AppStartupViewModel, SplashOverlay
│   ├── onboarding/       GenresScreen, ArtistsScreen, OnboardingViewModel
│   ├── home/             HomeScreen, HomeViewModel, MadeForYouScreen
│   ├── search/           SearchScreen, SearchViewModel, GenreScreen, GenreViewModel
│   ├── detail/           DetailScaffold, PlaylistScreen, AlbumScreen, ArtistScreen, *ViewModel
│   ├── player/           NowPlayingScreen, LyricsPage, QueuePage, PlayerViewModel
│   ├── sheets/           TrackOptionsSheet, AddToPlaylistSheet, CreatePlaylistDialog, CreditsSheet,
│   │                     ShareSheet, SleepTimerSheet, OutputDevicesSheet, TrackActionsHandler
│   ├── library/          LibraryScreen, LikedSongsScreen, EditPlaylistScreen, RecentlyPlayedScreen
│   ├── importer/         ImportPlaylistSheet, ImportViewModel
│   ├── downloads/        DownloadsScreen, DownloadsViewModel
│   ├── profile/          ProfileScreen, EditProfileSheet, YearInMusicScreen, WhatsNewScreen
│   └── settings/         SettingsScreen, PlaybackSettingsScreen, AudioQualityStorageScreen,
│                         EqualizerScreen, AboutScreen, SourcesSettingsScreen
├── navigation/           Routes, LumenNavHost
└── di/                   NetworkModule, DatabaseModule, PlaybackModule, SourceModule, DispatchersModule
```

## Appendix B — Known Limitations (by design)

| Topic | Limitation | Handling |
|---|---|---|
| Catalog | Audius and Jamendo are independent and CC music only | From Phase 11, JioSaavn and YouTube Music add mainstream music |
| Unofficial sources (Phase 11) | JioSaavn and YouTube Music are reverse-engineered and against their terms of service | Sideloaded APK for personal use only, never the Play Store; recorded in PROJECT.md |
| Source breakage (Phase 11) | Private endpoints and renderer JSON change without notice | Tolerant parsers, per-section errors, smart replace, source health probe, quick parser updates |
| JioSaavn region (Phase 11) | May be blocked outside India | Detected, marked "Unavailable in your region" and turned off |
| YouTube streams (Phase 11) | Signed URLs expire after about 6 hours and are throttled when downloaded in one piece | Re-resolve on 403; ranged requests of 10 MB or less |
| Licences (Phase 11) | BloomeeTunes is GPL-2.0; NewPipeExtractor is GPL-3.0 | Clean-room code; NewPipeExtractor chosen (D18), so a shared APK must come with Lumen's source |
| Accounts (Phase 11) | Spotify and Last.fm need the user's own developer keys, and were not tried live while building | Without keys the features show "Not set up in this build"; contract tests use fixtures written from the official docs |
| Charts cache (Phase 11) | Top charts for both sources are cached under the YouTube Music country, even though JioSaavn charts don't depend on it | Harmless: the JioSaavn charts are the same for every country, and the cache is daily |
| Offline home (Phase 11) | Top charts and source shelves need the network | Hidden while offline, like the other network sections |
| "Monthly listeners" (12) | Not provided by either source | Shows followers (Audius) or hides the line |
| Lyrics (14) | Few independent tracks have lyrics | Jamendo → LRCLIB → empty state |
| Lock screen / shade (36) | Styled by the system, not the app | The app provides content, artwork and actions |
| Crossfade (32) | No built-in ExoPlayer crossfade | v1 fade transition; v2 dual player |
| Instagram Stories (26) | The official story intent needs a Facebook App ID | Generic image share to Instagram |
| Jamendo terms | Free API is non-commercial only | The app stays personal and non-commercial |
| Blur below Android 12 | No `RenderEffect` | Tinted translucent fallback |
