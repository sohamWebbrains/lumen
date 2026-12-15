# Music Streaming APK — Project Overview

> Living document. Update it whenever a decision, feature, or status changes.

| Field | Value |
|---|---|
| App name | **Lumen** (locked) |
| Package name | **`com.lumen.music`** (locked) |
| Platform | Android only |
| Output | `.apk`, sideloaded only (the Phase 11 sources rule out the Play Store, D14) |
| Status | Phase 15 done on the computer: the signed 1.0.0 APK is built. Not released yet: the performance, TalkBack and release-APK checks await the phone (see `implementation_plan.md`) |
| Last updated | 2026-12-15 |

---

## 1. Vision

A music-streaming Android app with the depth of a mainstream streaming service, but with its **own identity**:

- **Own name, own icon, own UI.** No Spotify name, logo, icon, colors, layouts, or assets.
- **Design language inspired by ColorOS 17:** fully frosted, translucent, glass-like surfaces with soft blur, light depth, and fluid motion.
- **Free music** that streams full tracks with no subscription for the listener: legal sources (Audius, Jamendo) plus, from Phase 11, unofficial JioSaavn and YouTube Music sources, as in BloomeeTunes (D14).

### Non-goals
- Login, sign-up, or user accounts. The app is for personal learning and use only, with a local profile.
- Playing audio from Spotify. Spotify is used only through its official Web API, to import playlists (D15).
- A Play Store release. The JioSaavn and YouTube Music sources break those services' terms, so Lumen stays a sideloaded APK for personal use (D14).
- Copying code from BloomeeTunes (GPL-2.0). Lumen's sources are written from scratch (D17).
- iOS (for now).

---

## 2. Locked Decisions

| # | Decision | Choice | Reason |
|---|---|---|---|
| D1 | Primary music source | **Audius** | Free API, full-track streaming, millions of tracks, no listener account needed |
| D2 | Secondary music source | **Jamendo** | Creative Commons catalog (~600k+ tracks), full streams, fills genre gaps |
| D3 | Platform / language | **Kotlin (native Android)** | Best blur performance, best playback stack, smaller APK |
| D4 | UI toolkit | **Jetpack Compose** | Modern declarative UI, smooth animations, works with Haze |
| D5 | Playback engine | **Media3 ExoPlayer + MediaSessionService** | Background play, notifications, Bluetooth, Android Auto |
| D6 | Frosted glass | **Haze** + `RenderEffect` | Real-time backdrop blur, with a fallback on older devices |
| D7 | Source abstraction | Shared **`MusicSource` interface** | UI stays source-agnostic; new sources plug in later |
| D8 | Logo | **Concept B: Light ribbon**, a glass orb with a tapered light ribbon through the glowing core (`brand/00-concepts.png`) | Most distinctive, still readable at 48 px, echoes the ribbon artwork in the reference screens |
| D9 | Package name / applicationId | **`com.lumen.music`** | Matches the app name; personal, non-commercial app, so no owned domain is needed |
| D10 | Font | **Poppins** | Chosen by the user on 2026-12-10 in place of Lato (the first choice, picked to match the reference screens); open license (OFL) |
| D11 | Orientation | **Portrait only** (v1) | Every reference screen is portrait; landscape can come later |
| D12 | Default theme | **Dark** | The frosted glass looks best on dark; light and auto are in Settings since Phase 14 |
| D13 | Version control | **Git**, default branch `main`, Android `.gitignore` | `local.properties`, keystores and build output are never committed |
| D14 | More sources (Phase 11) | **JioSaavn** and **YouTube Music** (audio from YouTube) as unofficial catalog and streaming sources next to Audius and Jamendo | Chosen by the user on 2026-12-10 to match BloomeeTunes and add mainstream music. Accepted risks: it breaks the JioSaavn and YouTube terms of service, rules out the Play Store, and the private endpoints can change without notice. Replaces the earlier non-goals "no mainstream catalog" and "no scraping" |
| D15 | Spotify | **Official Web API, import only** (public links with a client-credentials token; the user's own playlists with Authorization Code + PKCE) | Spotify tracks are matched to playable tracks from the other sources; Lumen never plays Spotify audio |
| D16 | Last.fm | **Scrobbling and recommendations** through the official API (web auth, signed calls, offline queue) | Same features as BloomeeTunes; recommendations feed mixes, radio and Autoplay similar |
| D17 | BloomeeTunes code | **Clean-room**: its source is used only to learn endpoint names and request shapes | BloomeeTunes is GPL-2.0; copying its code would make Lumen a derivative work |
| D18 | YouTube audio | **NewPipeExtractor** v0.27.1 (GPL-3.0), behind Lumen's own `YouTubeExtractor` interface | Chosen at the start of Phase 11: it keeps up with YouTube's signature and `n`-parameter changes, which a home-made `/player` client would have to chase. Lumen stays a personal sideloaded app, so GPL-3.0 only matters if the APK is shared |
| D19 | Release signing | Own key in `~/keystores/lumen-release.jks`, read through `~/.gradle/gradle.properties`; builds without it fall back to the debug key | Keeps the key and its password out of the repo. Losing either file means installed copies can never be updated |
| D20 | Touch targets | **48 dp wide, at least 44 dp high** where controls are packed | 48 dp high everywhere would pull the chip rows and lists too far from the reference screens |
| D21 | Kotlin version | Stay on **2.4.21** | Hilt 2.61 cannot read Kotlin 2.5.0 metadata; try again with the next Hilt release |

---

## 3. Music Sources

> Verified against the live APIs and docs on **2026-12-10** (Phase 3 spike). Sample responses are saved as test fixtures in `app/src/test/resources/api/` (Jamendo `client_id` and personal emails scrubbed). Re-check these facts if a source starts failing.

### 3.1 Audius (primary)
- **Type:** Decentralized music platform, open REST API. Independent artists; strong in electronic, hip-hop and new music.
- **Auth:** None for read and stream. Every request carries `app_name=Lumen` (`AudiusAppNameInterceptor`). Audius also offers an optional API key (free plan: 10 requests/second, 500,000 requests/month); Lumen doesn't use one. A bearer token must never ship in the app.
- **Rate limits:** No rate-limit headers are returned. Stay well under 10 requests/second.
- **Host discovery:** `GET https://api.audius.co` returns `{"data":["https://api.audius.co"], ...}`. Today it lists a single gateway. `AudiusHostProvider` picks the first host, caches the list for 24 h in the `lumen_network` DataStore, switches to the next host on an I/O error or 5xx (`AudiusHostInterceptor`), and falls back to `https://api.audius.co` if discovery fails.
- **Endpoints (all verified):**

| Use | Endpoint | Notes |
|---|---|---|
| Trending | `GET /v1/tracks/trending` | `genre`, `time` (`week`, `month`, `allTime`), `offset`, `limit` |
| Underground trending (Fresh Finds) | `GET /v1/tracks/trending/underground` | `genre` works too |
| Track search | `GET /v1/tracks/search?query=` | `offset` paging; `sort_method=recent` exists |
| Artist search | `GET /v1/users/search?query=` | |
| Playlist search | `GET /v1/playlists/search?query=` | No album filter (`is_album`/`type` are ignored) |
| Album search | `GET /v1/search/autocomplete?query=` | Returns `albums`, `playlists`, `tracks`, `users`; Lumen uses `albums` |
| Track | `GET /v1/tracks/{id}` | |
| Artist | `GET /v1/users/{id}` | `profile_picture` 150/480/1000, `cover_photo` 640x/2000x |
| Artist tracks | `GET /v1/users/{id}/tracks` | `sort=plays` (Popular) or `sort=date` (Singles) |
| Artist albums | `GET /v1/users/{id}/albums` | |
| Related artists | `GET /v1/users/{id}/related` | |
| Playlist or album | `GET /v1/playlists/{id}` | Returns an array; tracks are embedded |
| Playlist tracks | `GET /v1/playlists/{id}/tracks` | |
| Stream | `GET /v1/tracks/{id}/stream` | `302` redirect to a signed content-node URL |

- **Not available:** `/v1/albums/search` (404), `/v1/tracks/recent` and `/v1/tracks/feed` (400). "New releases" = trending (`time=week`) in the chosen genres, kept to the last 45 days and sorted newest first.
- **Genre names** (verified with `genre=`): `Lo-Fi`, `Electronic`, `Hip-Hop/Rap`, `Ambient`, `Indie`, `Jazz`, `Acoustic`, `House`, `R&B/Soul`, `Soundtrack`, `World`, `Chill`. `Cinematic` returns nothing, so Lumen's Cinematic genre maps to `Soundtrack`.
- **Artwork:** size variants plus a `mirrors` list. The docs ask apps to retry failed images on the mirror hosts, so `Artwork.mirrors` keeps them.
- **Skipped tracks:** `is_delete`, `is_streamable = false`, `is_stream_gated` (paid or gated), and `access.stream = false`.
- **Known gap:** `album_backlink` only has a numeric `playlist_id`, not the hashed ID the API accepts, so Audius tracks don't link to their album.
- **Docs:** https://docs.audius.co (index at `/llms.txt`). **Terms:** credit the artist on every track.

### 3.2 Jamendo (secondary)
- **Type:** Creative Commons music platform, REST API v3.0. Base URL `https://api.jamendo.com/v3.0/`.
- **Auth:** `client_id` (in `local.properties`, compiled into `BuildConfig.JAMENDO_CLIENT_ID`) and `format=json`, added by `JamendoInterceptor`. Debug HTTP logs redact `client_id`.
- **Errors:** come back as HTTP 200 with `headers.status = "failed"` (for example, code 5 = invalid client ID). `JamendoMusicSource` turns them into `SourceApiException`.
- **Quota:** not published in the docs, and no rate-limit headers are returned. **Terms** (`devportal.jamendo.com/api_terms_of_use`): free for non-commercial use only; commercial use needs a deal with licensing@jamendo.com; one developer account per person.
- **Endpoints (all verified):**

| Use | Endpoint | Notes |
|---|---|---|
| Tracks (search, popular, genre, new, by artist, by ID) | `GET /tracks/` | `search`, `tags` (all must match), `fuzzytags` (any), `order` (`popularity_week`, `popularity_total`, `releasedate_desc`), `artist_id`, `album_id`, `type` (`single`, `albumtrack`), `datebetween=YYYY-MM-DD_YYYY-MM-DD`, `include` (`musicinfo`, `licenses`, `stats`, `lyrics`), `audioformat` (`mp31`, `mp32`, `ogg`, `flac`), `imagesize`, `limit` (max 200), `offset`, `fullcount=true` |
| Artists | `GET /artists/` | `id` takes several IDs separated by spaces, `namesearch`, `order` |
| Albums | `GET /albums/` | `artist_id`, `namesearch`, `order` |
| Album with tracks | `GET /albums/tracks/?id=` | |
| Playlists | `GET /playlists/?namesearch=` | |
| Playlist tracks | `GET /playlists/tracks/?id=` | Many public playlists are empty |

- **Quirks:**
  - Numbers inside nested track lists (album and playlist tracks) are strings, so the DTOs parse them leniently.
  - Image URLs take a `width` parameter (Lumen uses 200, 400 and 600). An artist `image` can be an empty string.
  - Lyrics are plain text without timestamps, and only some vocal tracks have them.
  - A playlist's `user_name` can be an email address, so Lumen shows only the part before the `@`.
  - There is no similar-artists endpoint.
  - The `audio` URL carries a signed `from` token, so stream URLs are resolved at play time: `mp31` for Low/Normal quality, `mp32` for High/Very high.
  - `audiodlformat=flac` makes `audiodownload` a real FLAC file with range support (checked live on 2026-12-14). Lumen uses it for Very high downloads, and `mp32` when `audiodownload_allowed` is false.
- **Terms:** non-commercial use; show the artist credit and the CC license (built from `license_ccurl`, for example "CC BY-NC-SA 3.0") on each track.

### 3.3 LRCLIB (lyrics fallback)
- `GET https://lrclib.net/api/get?track_name=&artist_name=&album_name=&duration=` returns `syncedLyrics` (LRC), `plainLyrics` and `instrumental`, or `404 TrackNotFound`.
- No API key. Clients must identify themselves with a `User-Agent` (Lumen sends `Lumen/<version> (Android; personal non-commercial music player)`). Identified clients get about 90 requests/minute per IP. Over the limit you get `429` with `Retry-After`.
- Order used by `LyricsRepository`: the track's own source (Jamendo lyrics) → LRCLIB → none. From Phase 11: LRCLIB synced → LRCLIB search → the track's own source (Jamendo, JioSaavn or YouTube Music) → none, with a manual lyrics search and a per-track offset.

### 3.4 JioSaavn, YouTube Music, YouTube, Spotify and Last.fm (Phase 11)
> JioSaavn and YouTube Music were checked against the live services on 2026-12-10 (scrubbed fixtures in `app/src/test/resources/api/{saavn,ytmusic}`, and `LiveApiSmokeTest` passed from this machine, outside India). Spotify and Last.fm could not be checked live because no developer keys are set; their fixtures in `api/{spotify,lastfm}` follow the official API docs.

- **JioSaavn (unofficial, verified):**
  - `GET https://www.jiosaavn.com/api.php?__call=<method>&_format=json&_marker=0&api_version=4&ctx=web6dot0`, with no key. `SaavnInterceptor` adds these, a browser `User-Agent` and the `L=<languages>` cookie (Hindi and English by default, set in Sources).
  - Methods used: `search.getResults` / `getAlbumResults` / `getArtistResults` / `getPlaylistResults` (`q`, `p` from 1, `n`), `autocomplete.get`, `content.getTopSearches`, `content.getTrending`, `content.getCharts`, `webapi.getLaunchData` (home modules in `modules` order), `song.getDetails` (`pids`), `content.getAlbumDetails`, `playlist.getDetails`, `artist.getArtistPageDetails` (top songs, albums, singles, similar artists), `webapi.get` (link tokens), `webradio.createEntityStation` + `webradio.getSong` (radio, which needs `ctx=android`), and `lyrics.getLyrics` (plain text with `<br>`).
  - Stream URLs: `more_info.encrypted_media_url` is DES/ECB (key `38346591`, PKCS5) over Base64. It decrypts to an `aac.saavncdn.com/..._96.mp4` URL; the suffix becomes `_160` or `_320` by quality (`320kbps: "false"` caps it at 160).
  - Errors come inside HTTP 200 as `{"status":"failure"}` or an `error` object. A missing song returns `{"status":"failure","msg":"something went wrong"}`, and a missing album returns empty fields. Text is HTML-escaped, sometimes twice (`&amp;amp;`).
  - Not region-blocked from this machine. A `403`/`451` or a region message turns the source off with a notice.
- **YouTube Music (unofficial, verified):** `POST https://music.youtube.com/youtubei/v1/{search,browse,next,music/get_search_suggestions}?prettyPrint=false` with the `WEB_REMIX` client (`clientVersion 1.20261208.11.00`), `hl=en`, `gl=<country>` and the saved `visitorData` (stored from the first response). Search filters use `params` per tab. Browse ids: `FEmusic_home` (plus one continuation), `FEmusic_charts` (with `formData.selectedValues=[country]`), `UC…` artist, `MPREb_…` album, `VL…` playlist, `MPLYt_…` lyrics (from the `next` tabs). Radio is `next` with `playlistId=RDAMVM<videoId>`. Pages continue with `continuation` tokens kept per query. Results in one list item come in separate columns (title, then artist • album • duration, then plays), which the parser keeps apart.
- **YouTube audio (verified):** **NewPipeExtractor v0.27.1** (GPL-3.0, from JitPack) resolves audio-only formats (`251` Opus about 160 kbps, `250`, `249`, `140` AAC 128 kbps). High takes the highest bitrate (Opus on a tie); Low and Normal take the lowest at 64 kbps or more. `googlevideo.com` URLs expire after about 6 hours, so a 403 resolves again; playback reads them in ranges of 10 MB or less (`ChunkedDataSource`) to avoid throttling.
- **Spotify Web API (official, import only, from the docs):** `https://accounts.spotify.com/authorize` (PKCE S256, scopes `playlist-read-private playlist-read-collaborative`, redirect `lumen://spotify-callback`), `POST /api/token` (`authorization_code`, `refresh_token`, and `client_credentials` with Basic auth when a client secret is set), `GET /v1/me`, `/v1/me/playlists` (pages of 50), `/v1/playlists/{id}` and `/{id}/items` (pages of 100, following `next`, episodes skipped; `/{id}/tracks` was removed in February 2026, and each song is now under `item`), `/v1/albums/{id}`, `/v1/tracks/{id}`. Up to 2,000 tracks per import. Spotify-made editorial playlists return 404, the developer account needs Premium, and a login lasts 180 days.
- **Last.fm API (official, from the docs):** web auth at `https://www.last.fm/api/auth/?api_key=&cb=lumen://lastfm-callback`, then `auth.getSession` (GET, signed). `track.updateNowPlaying` and `track.scrobble` (POST, signed, up to 50 per batch with `artist[i]`, `track[i]`, `timestamp[i]`). `artist.getSimilar` (unsigned) feeds the "Similar to" mix. `track.getSimilar` (unsigned) starts a radio for songs whose source has no radio of its own (Audius and Jamendo). `api_sig` = MD5 of the parameters sorted by name, joined as name+value, without `format` and `callback`, plus the shared secret. Errors `11`, `16` and `29` are retried; `9` (invalid session) disconnects.
- **Scrobble rule:** a track longer than 30 s scrobbles after it has played for half its length or 4 minutes, whichever comes first; paused time doesn't count. Scrobbles queue in Room (`scrobble_queue`) and a WorkManager job sends them when online.
- **LRCLIB additions (verified):** `/api/search?q=` (or `track_name` + `artist_name`) for the manual lyrics search and as a fallback, and `/api/get/{id}` for a chosen result.

### 3.5 Source rules
- Every track carries its `source` and a `TrackKey` of `<source>:<rawId>` (`audius:ZRRBr6`, `jamendo:2069449`, `local:<uuid>`, `fixture:<slug>`). Keys route lookups to the right source.
- Lists query both sources in parallel. `CatalogRepository` puts Audius first, then Jamendo, and removes duplicates by normalized title + artist. Search pages interleave the two sources.
- From Phase 11: `saavn:<songId>` and `ytmusic:<videoId>` keys join these. The merge order follows a user-set source priority, any source can be turned off, and a disabled source is skipped everywhere. A track that can't be played can be swapped for a match from another source (smart replace), remembered as an alias without rewriting the library.
- If one source fails, the other's results are still returned and the failed source is reported (`CatalogResult.failedSources`).
- Offline: no network calls. Catalog lists come back marked `offline`, single tracks come from the Room snapshot, and library data (likes, playlists, follows, history) always comes from Room.
- **Download quality** (chosen separately from streaming quality; High by default):

| Source | Low / Normal | High | Very high |
|---|---|---|---|
| Jamendo | `mp31` | `mp32` | FLAC if the artist allows downloads, else `mp32` |
| JioSaavn | 96 / 160 kbps | 320 kbps, or 160 if the song has no 320 | same as High |
| YouTube Music | lowest bitrate at 64 kbps or more | best audio available | same as High |
| Audius | fixed quality | fixed quality | fixed quality |

- Downloads live in `filesDir/downloads`, apart from the stream cache, and are never evicted or removed by Clear cache. Offline, downloaded songs play, and downloaded playlists and albums open from their saved copy.

---

## 4. Tech Stack

| Layer | Library |
|---|---|
| Language | Kotlin (latest stable) |
| UI | Jetpack Compose + Material 3 (heavily customized) |
| Glass / blur | Haze (`dev.chrisbanes.haze`), `RenderEffect` |
| Navigation | Navigation Compose |
| Playback | AndroidX Media3 (ExoPlayer, MediaSession, MediaSessionService) |
| Networking | Retrofit + OkHttp |
| JSON | kotlinx.serialization |
| Images | Coil (Compose) |
| Color extraction | AndroidX Palette (album-art-tinted glass) |
| Local DB | Room (liked songs, playlists, history, cache) |
| Preferences | DataStore |
| DI | Hilt |
| Async | Coroutines + Flow |
| Paging | Paging 3 (search results, long lists) |
| YouTube audio (Phase 11) | NewPipeExtractor (GPL-3.0) or Lumen's own InnerTube `/player` client; decided in Phase 11.0 |
| Credentials (Phase 11) | Encrypted DataStore with an Android Keystore key (Tink `Aead`) for Spotify and Last.fm tokens |
| Sign-in pages (Phase 11) | AndroidX Browser (Custom Tabs) for Spotify and Last.fm |
| Background jobs | WorkManager (new releases; from Phase 11 also playlist import and scrobble upload) |
| Build | Gradle 9.9.3 wrapper (Kotlin DSL) + version catalog (`gradle/libs.versions.toml`), AGP 9.5.3 with built-in Kotlin 2.4.21, KSP 2.3.15 |
| Testing | JUnit 4, Truth, MockK, Turbine, coroutines-test, MockWebServer, Robolectric, Roborazzi, Media3 test utils, Hilt testing, Compose UI test |
| Static analysis | Android Lint, detekt 2.0 (+ custom `lumen:NoComments` rule in `:detekt-rules`), ktlint 1.8 |
| Performance | Macrobenchmark (`:benchmark`), Baseline Profiles (`:baselineprofile`), LeakCanary (debug) |

### SDK targets
- **minSdk:** 26 (Android 8.0). Older devices get a translucent tint instead of blur.
- **Full blur:** Android 12+ (API 31).
- **targetSdk:** 37. **compileSdk:** 37.2 (`release(37) { minorApiLevel = 2 }`), because Compose BOM 2026.12 needs 37.1 or later. Platforms `android-37.0` and `android-37.2` (AGP installed 37.2 itself) and build-tools `36.0.0` are in `~/Android/Sdk`.

---

## 5. Architecture

Clean architecture with MVVM, in a single app module at first. Split it into modules when it grows.

```
UI (Compose screens)  ──>  ViewModels  ──>  Repositories  ──>  MusicSource implementations
                                                    │              ├── AudiusSource
                                                    │              ├── JamendoSource
                                                    │              ├── SaavnSource      (Phase 11)
                                                    │              └── YtMusicSource    (Phase 11, audio via YouTubeStreamResolver)
                                                    ├──>  Accounts: Spotify import, Last.fm (Phase 11)
                                                    └──>  Room (local data)
Playback: PlaybackService (MediaSessionService) <── PlayerController (UI-facing)
```

### Core abstraction
`MusicSource` (`data/source/MusicSource.kt`) is implemented by `AudiusMusicSource`, `JamendoMusicSource` and the debug-only `FixtureMusicSource`. Unsupported calls return empty lists or `null` instead of throwing. Phase 11 adds `SaavnSource` and `YtMusicSource`, and new methods with empty defaults: `homeFeed()`, `charts(region)`, `radio(seed)`, `searchSuggestions(query)` and `importPlaylist(url)`.
```kotlin
interface MusicSource {
    val id: SourceId
    suspend fun search(query: String, page: Int): List<Track>
    suspend fun trending(page: Int): List<Track>
    suspend fun trendingByGenre(genre: Genre, page: Int): List<Track>
    suspend fun freshFinds(page: Int): List<Track>
    suspend fun newReleases(genres: List<Genre>, page: Int): List<Track>
    suspend fun searchArtists / searchAlbums / searchPlaylists(query: String, page: Int)
    suspend fun popularArtists(genre: Genre?, page: Int): List<Artist>
    suspend fun track(id: String): Track?
    suspend fun artist(id: String): Artist?
    suspend fun artistTracks / artistSingles / artistAlbums(id: String, page: Int)
    suspend fun relatedArtists(id: String): List<Artist>
    suspend fun album(id: String): Album?
    suspend fun playlist(id: String): Playlist?
    suspend fun lyrics(track: Track): Lyrics?
    suspend fun streamUri(track: Track, quality: AudioQuality): String?
}
```

### Planned package layout
```
app/src/main/java/<package>/
├── core/            design system (glass components, theme, typography, motion)
├── data/
│   ├── source/audius/
│   ├── source/jamendo/
│   ├── source/saavn/, source/ytmusic/, source/youtube/   (Phase 11)
│   ├── source/spotify/, source/lastfm/                   (Phase 11, accounts)
│   ├── local/       Room DB, DAOs
│   └── repository/
├── domain/          models (Track, Artist, Album, Playlist), use cases
├── playback/        PlaybackService, PlayerController, queue
├── feature/
│   ├── home/
│   ├── search/
│   ├── library/
│   ├── player/
│   ├── artist/
│   └── playlist/
└── di/              Hilt modules
```

---

## 6. Design Language: Frosted & Translucent (inspired by ColorOS 17)

An original design inspired by the ColorOS glass aesthetic. It copies no OPPO assets and no Spotify layouts.

- **Glass surfaces:** Every bar, sheet, card, and the mini-player blurs the content behind it (Haze). Blur radius is about 20–40dp, with a white or black tint at 40–70% alpha.
- **Dynamic backdrop:** The colors of the current track's album art (Palette) tint the background gradient and the glass.
- **Edges:** A 1dp hairline border on glass (white at ~15–25% alpha), large corner radii (20–28dp), and soft shadows.
- **Light and dark themes:** Both are frosted. Dark is the default.
- **Motion (bubbly stretch, ColorOS-style):** Soft liquid-glass physics everywhere: squash-and-bounce on press, elastic stretch overscroll on every list, liquid tab indicators, jelly sliders, stretchy sheets, a mini-player to full-player morph, a breathing play bubble, and a bubble-burst like animation. All spring-based and 120Hz-friendly. The full spec (effects M1–M14, spring tokens, haptics) is in `implementation_plan.md` §3.
- **Typography:** Poppins (locked, D10; replaced Lato on 2026-12-10 at the user's request), with tight, airy spacing.
- **Haptics:** Subtle taps on play/pause, like, and seek.
- **Accessibility:** Contrast stays ≥ 4.5:1 on glass. Tint opacity increases automatically over busy backgrounds. Reduce motion turns off the decorative effects.
- **Logo usage:** Brand assets are in `brand/` (rules in `brand/20-brand-sheet.png`). The glass wordmark and lockups (`09`, `12`, `13`) go only on dark or colorful backgrounds. On light backgrounds (light theme, screen 37), use the ink wordmark `11-wordmark-ink.svg` with the glass orb. Keep clear space of 0.25 × the orb diameter. Minimum size: 24 px for the mark, 96 px wide for the horizontal lockup.
- **Visual references:** `reference-screens/` (37 screens + `00-overview.png`). Design tokens taken from them are in `implementation_plan.md` §2.

---

## 7. Features & Roadmap

The detailed screen-by-screen plan, with tasks, specs, tests and a Definition of Done for each phase, is in **`implementation_plan.md`**. Phase status is tracked there.

| Phase | Name | Screens |
|---|---|---|
| 0 | Prerequisites & decisions | — |
| 1 | Project scaffold & tooling | — |
| 2 | Design system + bubbly motion engine | Component gallery |
| 3 | Data layer (Audius, Jamendo, Room, DataStore) | — |
| 4 | Playback engine + system media controls | 36 |
| 5 | App shell, splash, onboarding | 01, 02, 03 |
| 6 | Home & Made for you | 04, 23 |
| 7 | Search & genres | 05, 06, 07, 35c |
| 8 | Content detail pages | 10, 11, 12, 25 |
| 9 | Player experience | 13, 14, 15, 16, 26, 27, 28 |
| 10 | Library & playlists | 08, 09, 17, 18, 19, 20, 35b |
| 11 | More sources: JioSaavn, YouTube Music, YouTube, Spotify import, Last.fm | Sources screen, Import sheet (no reference images) |
| 12 | Offline, downloads, storage | 21, 33, 35a |
| 13 | Profile, stats, What's new | 22, 24, 30 |
| 14 | Settings, audio FX, light theme | 29, 31, 32, 34, 37 |
| 15 | Polish, performance, QA, release APK | All |

---

## 8. Build & Run

```bash
./gradlew assembleDebug
./gradlew assembleRelease
./gradlew installDebug
./gradlew testDebugUnitTest lint detekt ktlintCheck
./gradlew verifyRoborazziDebug
./gradlew recordRoborazziDebug
./gradlew connectedDebugAndroidTest
```

- Modules: `:app`, `:benchmark` (Macrobenchmarks for startup, scrolling, the player and memory), `:baselineprofile` (profile generator), `:detekt-rules` (custom detekt rules).
- Debug APK: `app/build/outputs/apk/debug/app-debug.apk` (applicationId `com.lumen.music.debug`, so it installs next to release)
- Release APK: `app/build/outputs/apk/release/app-release.apk` (R8 + resource shrinking, 6.1 MB; NewPipeExtractor and its JavaScript engine are kept whole)
- **Signing:** the release build reads `lumen.release.storeFile`, `lumen.release.storePassword` and `lumen.release.keyAlias` from `~/.gradle/gradle.properties`. Back up that file and `~/keystores/lumen-release.jks`. A phone with an older release signed with the debug key must uninstall it first, which deletes its data, so export the library in Settings → Privacy before that.
- **Phone checks:** `tools/phone_qa.sh install|profile|benchmarks|memory|wakelocks|storage`, with one phone connected over USB. Results go to `qa/benchmarks/` (git-ignored).
- **Installing over USB:** Android does not compile an app's code on `adb install`, so it runs slowly until the phone does that itself. `tools/phone_qa.sh install` compiles it right away (`cmd package compile -m speed`).
- **Parity sheets:** `python3 tools/parity.py` puts every reference next to its app screenshot in `qa/parity/` (git-ignored; needs Pillow).
- **Compose reports:** add `-Plumen.composeReports` to a build. Types listed in `app/compose-stability.conf` count as stable.
- **Lumen Data** (debug builds only): a third launcher icon that loads trending tracks from each source separately and shows the Audius host, network state, Fixture mode and library counts. Its playback card plays the first Audius and first Jamendo trending track back to back ("Play Audius → Jamendo") and shows the player state, with play/pause and next. Everything is logged to Logcat under the tag `LumenData` (`adb logcat -s LumenData`).
- **Live playback check** (opt-in, needs the internet): `./gradlew testDebugUnitTest --tests '*LivePlaybackSmokeTest' -Plumen.liveApi=true` plays a real Audius track and then a real Jamendo track through the app's data-source chain, and checks that replaying from the cache makes no network requests.
- **Live API check** (opt-in, needs the internet): `./gradlew testDebugUnitTest --tests '*LiveApiSmokeTest' -Plumen.liveApi=true` calls the real Audius, Jamendo, JioSaavn and YouTube Music services through the app's network stack and checks that the stream URLs respond. Last.fm is not covered, because it needs a key.
- **Live download check** (opt-in, needs the internet): `./gradlew testDebugUnitTest --tests '*LiveDownloadSmokeTest' --tests '*LiveAppDownloadTest' -Plumen.liveApi=true` downloads one real song from each source and reads it back with no network, then downloads a song through the real app and checks the storage number against the files on disk.
- Room schemas are exported to `app/schemas/` by the Room Gradle plugin. `SchemaTest` fails if the entities change without a new schema. Bump `LumenDatabase.VERSION` and add a migration test for every schema change from v2 on.
- **Component Gallery** (debug builds only): a second launcher icon, "Lumen Gallery", shows every glass component and every M1–M14 effect. It has toggles for theme, reduce motion, dynamic color and Fixture mode, a glass intensity slider, and artwork palette chips.
- Genre tile art (`res/drawable-nodpi/genre_*.webp`) is generated by `python3 tools/genre_art.py app/src/main/res/drawable-nodpi` (needs Pillow and NumPy).
- Screenshot baselines live in `app/src/test/screenshots/` (`gallery/dark`, `gallery/light`, `gallery/sdk30`, `screens`, `screens/light` with a half-size light twin of every screen, and `screens/large-text` with a half-size twin at 200% text). The screen tests also fail on a missing label, clipped text or a small touch target. After an intended visual change, re-record them with `recordRoborazziDebug`.
- **JDK:** Temurin JDK 21.0.13.1 in `~/.local/jdk/jdk-21.0.13.1+2` (user-local, reinstalled on 2026-12-10 after the system Java was removed). The shell's `JAVA_HOME` still points to the old `/opt/jdk-21.0.13.1+2`, so run Gradle with `JAVA_HOME=$HOME/.local/jdk/jdk-21.0.13.1+2 ./gradlew …`, or update `~/.bashrc`. The foojay toolchain resolver downloads JDK 17 into `~/.gradle/jdks` for compilation. Unit tests run on Java 21 (needed by Robolectric SDK 36).
- `BuildConfig` fields: `JAMENDO_CLIENT_ID`, `AUDIUS_APP_NAME` (from `local.properties`, or environment variables in CI), `FIXTURE_MODE_AVAILABLE` and `HTTP_BODY_LOGGING` (true in debug, false in release). Phase 11 adds `SPOTIFY_CLIENT_ID`, `SPOTIFY_CLIENT_SECRET`, `LASTFM_API_KEY` and `LASTFM_SHARED_SECRET`, from the user's own Spotify and Last.fm developer accounts; without them those features show "Not set up in this build". `SPOTIFY_CLIENT_SECRET` is optional (it only lets public links import without connecting an account). Anything in `BuildConfig` can be read out of the APK, so leave the secrets empty in any build that is shared.
- Comments are banned in code: `./gradlew detekt` fails on any `//`, `/* */` or KDoc comment (`lumen:NoComments`).
- Colors written as `Color(0x…)` are only allowed in `core/designsystem/theme`: detekt fails on them anywhere else (`lumen:HardCodedColor`).
- Secrets go in `local.properties` (git-ignored) and are exposed through `BuildConfig`. Never commit them. It already holds `sdk.dir`, `JAMENDO_CLIENT_ID`, `JAMENDO_CLIENT_SECRET` and `AUDIUS_APP_NAME=Lumen`. The client secret is only for Jamendo OAuth (write actions), which the app doesn't use, so it is never compiled into the app.
- Jamendo `client_id` verified against `GET /v3.0/tracks` on 2026-12-09 (status `success`).
- Dev machine: Ubuntu 24.04 laptop (Intel i5-8365U, 23 GB RAM, KVM enabled).
- No Android Studio and no emulator. Builds run from the command line with Gradle. The Android SDK in `~/Android/Sdk` was reinstalled on 2026-12-10: command-line tools (latest), platform-tools 37.0.3, platforms `android-37.0` and `android-37.2`, build-tools 36.0.0, licenses accepted. The SDK manager now runs through Google's new "Android CLI" (`~/Android/Sdk/cmdline-tools/latest/bin/android --no-metrics sdk install …`); without `--no-metrics` it sends usage data to Google. `adb` is at `~/Android/Sdk/platform-tools/adb`; it is no longer on `PATH`.
- Device testing is done manually by the user after several phases, not in every phase. Testing happens on the user's **physical phone**: `./gradlew installDebug` or `adb install -r <file>.apk` over USB or wireless debugging, or copy the APK to the phone and tap it to install.
- Test phone: **OnePlus CPH2707**, Android 16 (API 36), OPlus ROM V16 (ColorOS-based). USB debugging is on. When you're asked to allow USB debugging, tick "Always allow from this computer". Also turn on *Install via USB* in Developer options before the first `installDebug`.

---

## 9. Legal & Attribution Checklist

- [ ] No Spotify name, logo, icon, colors, or copied layouts in Lumen's own identity. From Phase 11 the name "Spotify" appears only where the import feature names the service, following Spotify's attribution rules
- [ ] No OPPO / ColorOS assets (inspired by them, not copied)
- [ ] Artist credit visible on every track and in the player
- [ ] Jamendo CC license shown per track
- [ ] "Powered by Audius" / "Music from Jamendo" credits in About (since Phase 14 About says "Music from Audius, Jamendo, JioSaavn and YouTube Music" with links; the exact "Powered by Audius" wording is not used)
- [ ] Respect Jamendo's non-commercial terms unless licensed
- [x] Open-source licenses screen for all libraries
- [x] JioSaavn and YouTube Music are labelled in About as unofficial sources not affiliated with Lumen (Phase 11)
- [ ] Lumen is never published to the Play Store or any app store while the unofficial sources are in it (D14)
- [ ] No code copied from BloomeeTunes (D17)
- [ ] NewPipeExtractor (GPL-3.0) is used for YouTube audio (D18): any APK shared with someone else must come with Lumen's source under GPL-3.0
- [ ] Spotify and Last.fm keys and tokens are never committed, logged or written to Room

---

## 10. Open Questions

- Will user accounts or cloud sync ever be needed?
- ~~YouTube audio: NewPipeExtractor or Lumen's own `/player` client?~~ Decided 2026-12-10: NewPipeExtractor (D18).
- Spotify and Last.fm have not been tried against the live services yet: they need the user's own developer keys in `local.properties`.

---

## 11. Changelog

| Date | Change |
|---|---|
| 2026-12-09 | Project created. Locked Audius (primary) and Jamendo (secondary), Kotlin + Jetpack Compose, Media3, Haze, Hilt, Room, Retrofit, Coil. |
| 2026-12-09 | Scope: personal learning use only, so no login or sign-up. Added `prompt.txt` (image-generation prompt for 37 reference screens, saved to `reference-screens/`). |
| 2026-12-09 | Added `implementation_plan.md`: 15 phases (0–14) covering all 37 reference screens, design tokens, the bubbly stretch motion spec (M1–M14), and the testing strategy. Proposed app name Lumen, package `com.lumen.music`, font Lato. |
| 2026-12-09 | App name locked as **Lumen** (own brand, no Spotify name or logo). Added Part 2 to `prompt.txt`: glass logo and brand-asset prompt (concepts → app icons, adaptive/monochrome/notification/splash icons, wordmarks, lockups, brand boards), output to `brand/`. |
| 2026-12-09 | Logo locked: concept B (Light ribbon). Final brand assets to be generated into `brand/` (Part 2, Steps 2–3 of `prompt.txt`). |
| 2026-12-09 | Brand assets complete in `brand/` (15 assets + 3 boards) and checked: sizes, transparency, launcher-icon safe zones, flat single-color themed and notification icons, and legibility down to 24 px. Rule added: use the ink wordmark on light backgrounds. |
| 2026-12-09 | Android Studio (snap) and the emulator removed. Builds use the Gradle command line; testing is done on the physical phone. |
| 2026-12-09 | **Phase 0 complete.** SDK checked (`android-37.0`, build-tools 36.0.0, platform-tools 37.0.3, JDK 21.0.13). The phone (OnePlus CPH2707, Android 16) is listed by `adb devices`. Jamendo `client_id` obtained, verified, and stored with the secret in the git-ignored `local.properties`. Locked D9–D13: package `com.lumen.music`, Lato, portrait only, dark by default, git on `main`. Ran `git init` and added an Android `.gitignore`. |
| 2026-12-09 | **Phase 1 complete.** Gradle wrapper 9.9.3, version catalog, `:app` (Hilt `LumenApp`, edge-to-edge portrait `MainActivity`, `LumenRoot` placeholder), package skeleton, debug/release build types with `BuildConfig` secrets, R8 rules, `:benchmark` + `:baselineprofile`, `:detekt-rules` with a comment ban, ktlint, Roborazzi baseline, CI workflow. JDK 17 toolchain auto-provisioned; compileSdk raised to 37.2 for Compose BOM 2026.12. All command-line checks pass. Device testing is done manually by the user after several phases, not in every phase. |
| 2026-12-09 | **Phase 2 complete.** Design system and bubbly motion engine. Lumen dark and light tokens (Lato, shapes, dimens, glass tones), the artwork-palette backdrop with drifting orbs, and 25 glass components (surface, card, row, chip, buttons, play bubble, like, text field, switch, jelly slider, seek bar, segmented pills, nav bar, top bar, dial, sheet, dialog, snackbar, empty state, shimmer, avatar, artwork, source badge, headers). Motion M1–M14: bubble press indication, app-wide elastic overscroll, liquid indicator, chip pop, stagger, like burst, drag lift and stretchy pull-to-refresh; M7 is a placeholder until Phase 9. `OverlayHost` with stacked sheets, dialogs and toasts over a second Haze layer. Material Symbols Rounded icons, adaptive, monochrome and notification icons, and the Android 12 splash. Debug Component Gallery. 154 tests, 94 Roborazzi baselines (dark, light and sdk 30 fallback). All command-line checks pass; the on-device feel check is left for the user. |
| 2026-12-10 | **Phase 3 complete.** Data layer. API spike verified Audius, Jamendo and LRCLIB against the live services (§3 rewritten; fixtures saved). Domain models and `TrackKey`; `MusicSource` with Audius (host discovery, 24 h cache, failover, `app_name`), Jamendo (`client_id`, lenient parsing, CC licenses) and a debug Fixture source with the reference content; LRCLIB lyrics fallback. OkHttp: 20 MB cache, 10 s/20 s timeouts, retry with backoff (2 retries, GET only). Repositories: Catalog (merge, dedup, partial failure, offline), Search (Paging 3, interleaved), Library, History, Lyrics, Mix cache, `GenreCatalog` (12 genres). Room `LumenDatabase` v1 (11 tables, exported schema), DataStore `UserPreferences` (25 settings), `ConnectivityObserver`. Debug "Lumen Data" screen. 249 unit tests (95 new) pass, plus an opt-in live API test that passed against the real services. Lint run was interrupted because the Android SDK and the `/opt` JDK were removed from the machine during the build. |
| 2026-12-10 | Toolchain reinstalled user-locally after the system Java, `~/Android/Sdk`, `/opt` JDK and `~/.gradle` were removed from the machine: Temurin JDK 21.0.13.1 in `~/.local/jdk`, Android SDK in `~/Android/Sdk` (§8). Phase 3's interrupted Lint run now passes. |
| 2026-12-10 | **Phase 4 complete.** Playback engine. `PlaybackService` (`MediaLibraryService` + ExoPlayer: music audio focus, pause when headphones unplug, network wake lock) with the data-source chain cache → `lumen://` resolver → OkHttp. The cache is keyed by `TrackKey`, so replays need no network. `PlayerController` wraps a `MediaController` (state flow ticking every 250 ms, queue commands, shuffle and repeat). Stale-URL recovery: one fresh resolve on HTTP 4xx, then "Couldn't play this track" and skip. Notification with the Lumen icon, accent color, artwork, like and shuffle buttons. Browse tree (Recent, Liked, Mixes) and playback resumption. Play history recorded with real listening time. `POST_NOTIFICATIONS` asked when playback first starts. Debug "Play Audius → Jamendo" button. A live test played real Audius then Jamendo tracks back to back and replayed from cache with 0 requests. 283 unit tests (34 new) pass; ktlint, detekt, Lint, screenshot checks, debug and release builds (release about 4.2 MB) all pass. The notification and lock-screen look, Bluetooth buttons and call handling still need checking on the phone. |
| 2026-12-10 | **Phase 5 complete.** App shell, splash and onboarding (screens 01, 02, 03). `LumenShell` layers the backdrop, the content (a Haze source), the floating glass mini-player and nav bar, the expandable player placeholder, the overlays and the splash. Content pads itself with `LocalBottomChromePadding`. Type-safe navigation with chrome modes: none during onboarding, mini-player only on detail screens, full on the tabs. The splash bloom (900 ms) covers startup: Audius warm-up and paused last-queue restore, at most 3 s. Onboarding: 12 large glass chips (at least 1 genre), then an artist grid (popular artists for the chosen genres, debounced search, shimmer, retry pill) that follows the picked artists and sets `onboardingDone`. The mini-player supports tap to expand, swipe to skip, and swipe up. Interim Home with Trending, and Coming-soon tabs. Fixed a Phase 2 `BubbleButton` bug that drew square corners behind the pill. 327 unit tests (44 new), including a Hilt end-to-end onboarding test with relaunch. Parity checked for 01, 02 and 03; ktlint, detekt, Lint, screenshot checks, debug and release builds pass. The feel on the phone still needs the user's check. |
| 2026-12-10 | **Phase 6 complete.** Home and Made for you (screens 04, 23). Mix engine: Daily Mix 1–4 pair the user's top genres (history, else onboarding) with related genres and blend 40% liked or played tracks with 60% trending-by-genre from both sources, shuffled with a date seed. Fresh Finds, New for you, Throwback and On Repeat are built too. Mixes and their genres are cached per day (Room v2, AutoMigration), so they stay the same all day and change the next day. Mixes with fewer than 5 tracks are hidden. Generated orb art per mix, also used as the artwork placeholder everywhere (including the mini-player). Home: header with greeting, unread bell and avatar; All/Music/Mixes/New filters; 2×3 shortcuts from recent contexts; Made for you carousel; Trending; Fresh releases; Recently played artists. Each section loads, fails and retries on its own; pull-to-refresh; offline banner. Made for you: wide mix cards, tap opens the mix, long-press quick-plays with a squash. Detail screens of later phases open a placeholder. 367 unit tests (40 new), including a migration test, a shell test that taps Trending and sees the mini-player, and a Hilt navigation flow. Parity checked for 04 and 23; ktlint, detekt, Lint, screenshot checks, debug and release builds pass. KSP incremental processing turned off. Live data on the phone still needs the user's check. |
| 2026-12-10 | **Phase 7 complete.** Search and genres (screens 05, 06, 07, 35c). Search browse with recent-search pills and 12 genre tiles with generated abstract art (`tools/genre_art.py`). The field morphs into the results state. Results: a 300 ms debounce, and a newer query cancels the one in flight. The Top tab ranks the first page of songs, artists, albums and playlists from both sources (exact > prefix > contains, then popularity) under a Top result card. The Songs, Artists, Albums and Playlists tabs are merged Paging 3 lists with source badges and liquid tab pills. Tapping a song plays the results as the queue and saves the query. 35c no-results with spelling, artist and genre suggestions; offline and error states. Genre pages: a hero with parallax and stretch-zoom, popular playlists, top tracks (⋯ opens a stub Track options sheet) and artists to follow with a follow badge. The genre page sits under the Search tab. 422 unit tests (55 new), including a shell test (type → results → Songs tab → tap → plays) and a Hilt flow (genre tile → genre page; "midnight" → results). Parity checked for 05, 06, 07 and 35c; ktlint, detekt, Lint, screenshot checks, debug and release builds pass. Live data on the phone still needs the user's check. |
| 2026-12-10 | **Phase 8 complete.** Content detail pages (screens 10, 11, 12, 25). A shared `DetailScaffold` with a palette tint, a glass top bar whose title fades in as the hero title scrolls under it, cover parallax, stretch-zoom and reflection, and loading, offline, error and not-found states. The playlist page serves remote Audius and Jamendo playlists, local playlists (live from Room) and daily mixes. The album page has release info and "More by this artist". The artist page has a full-bleed hero, Follow (persisted, chip pop and haptic), Popular top 5, Albums/Singles discography, related artists (Audius related, Jamendo by shared genre tags) and About. Song credits sheet (Source and License always shown, with links), reached from Track options, which also gains Go to album and Go to artist. Save to library for playlists and albums (Room v3, AutoMigration 2→3), share chooser, add all to queue, shuffle mode. 466 unit tests (44 new), including shell tests (follow persists, row 3 plays at index 3, credits from track options) and a Hilt flow (genre → artist → follow; search → album → credits). Parity checked for 10, 11, 12 and 25; ktlint, detekt, Lint, screenshot checks, debug and release builds pass. Live content on the phone still needs the user's check. |
| 2026-12-10 | **Font changed from Lato to Poppins** at the user's request. Poppins Regular, Medium, SemiBold, Bold and Black TTFs (from Google Fonts) are in `res/font`, its OFL license is in `assets/licenses/poppins-OFL.txt`, and the Lato files are removed. `LumenTypography` keeps the same sizes, weights and line heights. Screenshot baselines re-recorded. |
| 2026-12-10 | **Phase 9 complete.** Player experience (screens 13, 14, 15, 16, 26, 27, 28). `ExpandablePlayer` is now one `AnchoredDraggable` layer that morphs from the mini-player into the full player (M7): size, corners and margins follow the drag, the artwork flies between its two positions, a squash while dragging, and the drag can be caught mid-flight; a 30% positional threshold or a fling settles it, and Back goes page → Now Playing → collapsed. Now Playing: palette backdrop, artwork swipe for next/previous with rubber-band, double-tap to like, shuffle/repeat with active dots, output chip, sleep-timer chip, share, queue, and a Lyrics card. Lyrics: LRC parser handles several time tags per line, the `[offset:]` tag and malformed lines; the current line auto-scrolls to 35% with a stretch spring, tapping a line seeks, manual scrolling pauses auto-scroll for 3 s; loaded only while the player is open, with offline and unavailable states, hidden when Show lyrics is off. Queue: "Next in queue" (user-added) above "Next from: <context>"; Add to queue now lands at the end of the user queue, ahead of the context; drag to reorder within a section (Reorderable + M13, off while shuffling), swipe left to remove, tap to jump, accessibility move/remove actions. One shared Track options sheet (replaces the stub) driven by `TrackActionsHandler`: like, play next, add to queue, go to album/artist, share, credits, sleep timer, hide with Undo; Add to playlist and Download show "later update" toasts until Phases 10 and 11. Share: a share card drawn with `rememberGraphicsLayer` → PNG in `cacheDir/share/` → `FileProvider`, Copy link, Save image (MediaStore), Instagram and WhatsApp (shown only when installed), and the system chooser. Sleep timer lives in `PlaybackService`: countdown, 10 s fade that ends exactly at the deadline, pause, volume restored; End of track uses `pauseAtEndOfMediaItems`. Output devices: speaker, Bluetooth (A2DP/LE/hearing aid), wired and USB from `AudioManager`, refreshed by `AudioDeviceCallback`, routed with `setPreferredAudioDevice`, system output switcher for more, and a STREAM_MUSIC volume slider. 526 unit tests (60 new: LRC parsing and timeline, sleep timer on a fake clock, queue order and drafts, player controller queue and hide, output mapping, share file/URI/intents, and 13 Compose tests for drag thresholds, controls, queue, sheets and lyrics). Parity checked for 13, 14, 15, 16, 26, 27, 28 (plus light theme, timer chip and offline lyrics); ktlint, detekt, Lint, screenshot checks, debug and release builds pass. Known limit: with shuffle on, ExoPlayer places Play next / Add to queue items at a random shuffle position. The gesture feel at 120 Hz, Bluetooth switching and sharing to real apps still need the user's check on the phone. |
| 2026-12-10 | **Phase 10 complete.** Library and playlists (screens 08, 09, 17, 18, 19, 20, 35b). One live Room `UNION ALL` query merges local playlists, saved playlists and albums, and followed artists, with pinned items first and four sorts (Recents by the later of added and last played, Recently added, Alphabetical, Creator). Room v4 (AutoMigration 3→4) adds `pinned` to saved collections and followed artists. Library: filter chips, Downloaded → a Downloads placeholder until Phase 11, search in place, grid/list toggle (saved with the sort in preferences), a Liked Songs row, long-press Pin/Edit/Delete/Unfollow/Remove, "+" → create → the new playlist page, and the 35b empty state with Find music. Liked Songs: glass heart orb with a sheen, play, shuffle, and a disabled Download switch until Phase 11. Add to playlist now works from every Track options sheet: multi-select, "Already in <name>" for duplicates, and New playlist creates it with the track inside. Create dialog with autofocus and the keyboard shown. Edit playlist: Photo Picker cover copied into app storage, name, description, drag reorder (M13), remove, and accessibility actions, all kept in a draft and saved in one transaction (original `addedAt` kept, the replaced cover file deleted), with a discard prompt. Local playlist pages gain Edit and Delete. Recently played: Today/Yesterday/This week/Earlier by local calendar day, sticky headers whose glass shows only while stuck, play from a row, and Clear history with a confirmation. 570 unit tests (44 new), including DAO union and sort tests, the 3→4 migration, history grouping across midnight and time zones, add-to-playlist duplicates, the edit transaction, and a UI flow (create in 08 → add from Now Playing → shows in 08 and 10). Parity checked for 08, 09, 17, 18, 19, 20 and 35b; ktlint, detekt, Lint, screenshot checks, debug and release builds pass. The Photo Picker, keyboard and drag feel still need the user's check on the phone. |
| 2026-12-10 | **Phase 11 added: more sources** (BloomeeTunes parity), and the old Phases 11–14 moved to 12–15 in `implementation_plan.md`. D14–D17 locked: unofficial JioSaavn and YouTube Music sources (audio from YouTube), Spotify import through the official Web API, Last.fm scrobbling and recommendations, and clean-room code with nothing copied from BloomeeTunes (GPL-2.0). Non-goals rewritten: "no mainstream catalog" and "no scraping" are gone; no Play Store release and no Spotify playback are added. §3.4 lists the planned endpoints, still to be verified in the Phase 11 spike. Open question added: NewPipeExtractor (GPL-3.0) or Lumen's own YouTube client. |
| 2026-12-14 | **Phase 11 complete** (Spotify and Last.fm still to be tried live). **Sources:** JioSaavn and YouTube Music join Audius and Jamendo in search, Home, detail pages and playback, each with its badge; YouTube audio is resolved by NewPipeExtractor (D18) and read in ranges of 10 MB or less. Source order and on/off switches apply everywhere, and a region-blocked source turns itself off with a notice. **Sources screen:** priority by drag, default search source, JioSaavn languages, YouTube Music country, music videos, smart replace, scrobbling, and Connect/Disconnect for Spotify and Last.fm with the number of scrobbles waiting to be sent. **Import:** Spotify, JioSaavn and YouTube Music links become local playlists through `PlaylistImportWorker`, with progress and a list of songs not found; a connected Spotify account lists its own playlists. An import stopped midway finishes the same playlist without duplicates. **Last.fm:** scrobbles queue in Room and are sent when online; similar artists feed a "Similar to" mix, and similar tracks start a radio for songs whose source has none. **Smart replace:** a song that fails plays from another source, and the choice is remembered until Reset source. **Lyrics:** LRCLIB search fallback, the track's own source, a manual search sheet and a saved timing offset. **Home and search:** Top charts, source shelves (hidden offline) and search suggestions. Room v5 (AutoMigration 4→5) adds five tables; tokens are encrypted with Tink and an Android Keystore key. 715 unit and screenshot tests: 710 pass, 5 opt-in live tests are skipped by default. Run separately, `LiveApiSmokeTest` passes 4 of 4 (Audius, Jamendo, JioSaavn, YouTube Music). ktlint and detekt are clean, Lint has 0 errors and 7 warnings, and debug and release builds pass (release APK 5.7 MB). Known limits: Spotify and Last.fm are tested only against fixtures written from their docs, because no keys are set; playback, the account logins, imports and scrobbling on the phone still need the user's check. |
| 2026-12-14 | **Phase 12 complete** (two checks on the phone still open). Offline, downloads and storage (screens 21, 33, 35a). **Engine:** `LumenDownloadService` and Media3 `DownloadManager`, two at a time, Wi-Fi only by default, in a download cache that is never evicted. Playback reads downloads first, then the stream cache, then the network. Links that expire mid-download are resolved again, and a file that changed starts over instead of being mixed. **Downloads (21):** storage ring, playlists, albums and songs with progress rings, tap to pause or resume, swipe to remove, pull to refresh. Songs, playlists, albums and Liked Songs can be downloaded; Liked Songs and own playlists follow later changes. **Audio quality & storage (33):** separate streaming and download quality (FLAC for Very high Jamendo downloads), a Wi-Fi only switch, a cache limit applied at the next start, and Clear cache, which never touches downloads. **Offline (35a):** a cloud-slash state with Go to Downloads, one global Offline banner in place of the per-screen ones, and saved copies of downloaded playlists and albums. Streams are now cached per quality. Room v6 (AutoMigration 5→6). 766 unit and screenshot tests: 756 pass, 10 opt-in live tests are skipped by default. Run separately, all 10 live tests pass: a real song downloaded from each of the four sources, and one through the real app with the storage number equal to the files on disk. ktlint and detekt are clean, Lint has 0 errors and 7 warnings, and debug and release builds pass (release APK 5.8 MB). Still to check on the phone: a downloaded playlist in airplane mode, and the storage number against `adb shell du`. |
| 2026-12-14 | **Phase 13 complete** (phone checks still open). Profile, stats and What's new (screens 22, 24, 30). **Stats:** minutes, top genre, top 5 artists and songs, longest streak and listening by hour, for the last 30 days, this year and all time, in the phone's time zone; the same song on two sources counts once. **Profile (22):** local name and photo, stat cards, a Year in Music banner, playlists and recently played artists. **Year in Music (24):** a story with a page every 6 s, tap to move, hold to pause, count-up number, drifting bubbles with tilt parallax, and a summary card shared through the same sheet as songs. **What's new (30):** `NewReleasesWorker` checks followed artists and saved playlists every 12 h, and pull-to-refresh checks at once. The first check of an artist only announces a release from the last 30 days, so old albums never show up as new. A system notification (setting `notifyNewReleases`) opens What's new. The Home bell is now always visible, with a dot for unread updates. Room v7 (AutoMigration 6→7). 848 unit and screenshot tests: 838 pass, 10 opt-in live tests are skipped by default and were not run this time. ktlint and detekt are clean, Lint has 0 errors and 9 warnings, and debug and release builds pass (release APK 5.7 MB). Still to check on the phone: tilt, the photo picker, sharing to real apps, the system notification, and release checks against real artists. |
| 2026-12-14 | **Phase 14 complete** (listening checks on the phone still open). Settings, audio effects and the light theme (screens 29, 31, 32, 34, 37). **Settings (31):** theme, glass intensity, dynamic color, reduce motion, notifications, privacy (clear search or play history, export the library as JSON), and links to every other settings page. **Playback (32):** crossfade as a 1–12 s fade out and in, gapless, normalize volume (API 28+), autoplay of similar songs, show lyrics, mono. **Equalizer (29):** six bands, six presets, bass and treble knobs, re-applied whenever the audio session changes. **About (34):** music credits and the license of every library. **Light theme (37):** all screens checked in light and fixed for contrast, with a 400 ms cross-fade and Auto following the phone. New detekt rule `lumen:HardCodedColor`. Every screen now has a light screenshot too. |
| 2026-12-15 | **Phase 15 done on the computer** (phone checks open, not released yet). **Motion:** artwork flies from lists into detail pages. **Accessibility:** labels on every control, layouts for 200% text, 48 dp track rows, stronger glass tint over busy artwork, and screen tests that check all of it. **Robustness:** screens recover when the network returns, the queue is saved every 5 s, and offline playback moves on to the next downloaded song. **Performance:** less recomposition during playback, new benchmarks and a hand-written baseline profile; nothing has been measured yet. **Release:** own signing key (D19) and a signed 1.0.0 APK of 6.1 MB. Coil 3.7.0. 946 unit and screenshot tests: 936 pass, 10 opt-in live tests are skipped. ktlint and detekt are clean, and Lint has 0 errors and 13 warnings. Still to do on the phone: spring tuning at 120 Hz, the performance targets, TalkBack, screen 36, and the manual script on the release APK. |
| 2026-12-15 | **Speed pass** after the first run on the phone felt laggy. Measured there before the changes: 146% of one CPU core while idle on Home, and 30% and 78% janky frames in two scroll runs. Causes: every glass card blurred the drifting backdrop live, and the USB install left the code uncompiled. **Drawing:** content cards share one small pre-drawn backdrop (`SharedBackdrop`); only the bottom chrome and the overlays still blur live; the drift runs at about 30 fps; generated art is rendered once in the background (`MixArtImage`). **Loading:** the splash is 450 ms and no longer waits for startup tasks; Home shows the last saved content first (`HomeSnapshotStore`, 3 days); Home and Search show the first source's results without waiting for the others; reopened pages come from memory for 10 minutes (`RecentPages`; the release checker skips it); playback starts after 0.5 s of buffer. 959 tests: 949 pass, 10 opt-in live tests are skipped. The new version has not been measured on the phone; the user is testing it by hand. |
