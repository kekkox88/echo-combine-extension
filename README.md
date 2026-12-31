# Nalivy Combine (fork)

Fork of [Combine Extension](https://github.com/thenewgessiko/echo-combine-extension) by kekkox88.
It has its own extension id (`nalivy_combine`) and can live next to the official Combine.
Podcasts are handled by Nalivy Core, not by this extension.
Upstream v1.0.9 matching improvements are included: native metadata stream reuse, metadata provider as audio provider, shared ISRC aliases, multilingual matching, album artist fallback and Unknown-artist alias matching.

**Nalivy Core synergy (v1.3.0):**

- Nalivy Core RSS podcasts (`show:...` shows, `ep:...` episodes) are filtered from metadata search like Spotify podcasts, and podcast episodes are never used as song matches.
- Native Core streams receive the track ISRC, album and duration, so Core matches the exact recording.
- Quality-first probes ask Core for a 6 s FLAC-only race (`nc_budget_ms`, `nc_lossless_only`): HQ lanes only, no lossy reserve, no lossy rescue.
- The match data keeps the album, so deferred and priority searches pass it to Core.

**Quality first: play FLAC from another provider** (setting, default ON).

- Priority Mode and Classic Mode: when the provider that answers gives lossy audio (AAC, MP3, Opus), Combine asks the other configured providers for FLAC and plays it if one has it.
- The upgrade is decided by the source title (`Nalivy Core · opus`, `Nalivy Core · flac`, `FLAC`, `320kbps`). A generic title (`Quality 320`, `Audio source 1`) is never probed and never replaced.
- Only real FLAC counts as an upgrade. All alternative providers are asked at the same time: the first FLAC answer wins. The probe is bounded to 7 seconds (6 s each, direct queries only for 2.5 s): a slow alternative never holds playback.
- Timing rules (v1.2.0): normal search 6 s, deferred provider search 12 s, Priority Mode 10 s in total across all providers, best candidate first (same ISRC, then exact title, then closest duration).
- Manual provider switch from the Server menu is unchanged: the provider you pick is the provider that plays.

Example: Preferred = Nalivy Core, 2nd = Deezer. "Fine With You" has no FLAC in Nalivy Core, so Nalivy answers Opus; Combine then asks Deezer and plays its FLAC.

# 🎵 Echo Combine Extension ☆

[![Stable release][release-badge]][stable-download]
[![MAIN build][main-badge]][main-runs]
[![DEV snapshot][dev-badge]][dev-runs]
[![Android][android-badge]][echo]
[![JDK 21][jdk-badge]](#build-from-source)

**One metadata provider. Up to ten audio providers.**

Combine Extension is a music extension for [Echo][echo] that separates metadata and library operations from audio playback. For example, you can use **Spotify** for metadata, **Deezer** for primary audio, and up to nine additional audio providers as alternatives.

Combine supports up to **10 stream providers + 1 metadata provider**, for a total of **11 configurable providers**.

**The metadata provider can also be used as an audio provider.** Audio availability, subscriptions, authentication, and regional restrictions still depend on the selected providers.

[Download stable][stable-download] · [DEV builds][dev-runs] · [Configuration](#configuration) · [Build from source](#build-from-source) · [Report an issue][issues]

## Features

- Configurable metadata extension for browsing, search, albums, artists, playlists, and supported library actions.
- Support for up to **10 stream providers + 1 metadata provider**; the metadata provider can also be selected as an audio provider.
- One preferred audio provider and up to nine alternative audio providers.
- Dynamic provider configuration with progressive slot visibility up to the 10th stream provider.
- **Priority Mode**: search in priority order and stop at the first playable match.
- **Classic Mode** runs up to four provider searches concurrently and preserves provider order.
- **Universal audio discovery**: up to six search queries, available search tabs, and paginated results.
- **Album fallback**: inspect matching album candidates when direct track searches fail.
- Strict title, artist, and recording-version matching to reduce wrong-track playback.
- Separate Server and Sources menus in Priority Mode, with dynamic audio quality labels.
- Optional **Diagnostic Mode (DEV)** with timing information and copyable reports.
- Multilingual localization with 13 supported languages and automatic language detection.

## How it works

```text
Echo → Combine → metadata provider (e.g. Spotify)
                 ├─ Search, home, library, albums, artists, playlists
                 └─ Track details and supported library actions

Playback → preferred audio provider (1st)
         → alternative audio provider (2nd)
         → alternative audio provider (3rd)
         → alternative audio provider (4th)
         → alternative audio provider (5th)
         → alternative audio provider (6th)
         → alternative audio provider (7th)
         → alternative audio provider (8th)
         → alternative audio provider (9th)
         → alternative audio provider (10th)
         → matched track → playable streams
```

Combine retains the metadata track's identity and replaces its streams with results from configured audio providers. Available library actions depend on the metadata extension's capabilities.

## Installation

1. Install [Echo][echo] and enable the music provider extensions you want to use.
2. Download the `.eapk` asset from the [latest stable release][stable-download].
3. Import the `.eapk` through Echo's extension manager.
4. Open Combine Extension settings and configure the metadata and audio providers.

**Extension ID:** `echo_combine`

> [!IMPORTANT]
> A GitHub Actions artifact is not a published GitHub Release. If you download a workflow artifact, extract its ZIP to obtain the `.eapk`. Echo's GitHub update check requires an actual published release with a valid tag.

### Release channels

| Channel | Branch | Workflow | Package distribution | Updates |
| --- | --- | --- | --- | --- |
| **Stable** | `main` | `MAIN build` | [GitHub Releases][stable-download] and Actions artifacts | GitHub Releases updater |
| **Development** | `dev` | `DEV snapshot` | [GitHub Actions artifacts][dev-runs] | Manual import |

Both channels use the same extension ID, so installing a DEV package replaces the stable package. DEV packages do not use the stable release update endpoint.

## Configuration

Open **Echo → Settings → Extensions → Combine Extension**.

| Setting | Description |
| --- | --- |
| **Metadata Extension** | Provider for browsing, track information, and supported library actions. |
| **Preferred Stream Extension** | Highest-priority audio provider; `None` disables the audio chain. |
| **2nd–10th Alternative Stream Extension** | Up to nine alternative audio providers, shown progressively. |
| **Priority Mode** | Stop at the first playable match and keep alternative providers visible. |
| **Diagnostic Mode (DEV)** | Include search details in an Echo error report when no audio is found. |

### Provider limits

| Provider type | Maximum slots |
| --- | ---: |
| Metadata Provider | 1 |
| Preferred Stream Provider | 1 |
| Alternative Stream Providers | 9 |
| **Total Stream Providers** | **10** |
| **Total Configurable Providers** | **11** |

Example configuration: **Spotify** (metadata) → **Deezer** (preferred audio) → **YouTube Music** → **SoundCloud** → additional audio providers.

The provider order is configurable. Duplicate selections are ignored. The metadata provider can also be chosen as an audio provider. An unset slot or `None` ends the priority chain.

Additional stream provider slots appear progressively as previous slots are configured, up to the 10th stream provider.

> [!IMPORTANT]
> When the metadata provider is also selected as audio, it occupies one of the 10 stream provider slots.

### Playback modes

| Mode | Behavior |
| --- | --- |
| **Priority ON** | Search sequentially by priority; stop at the first playable match; keep alternative providers available for manual selection. |
| **Priority OFF** | Classic Mode (default) searches up to four providers concurrently and orders results by priority and quality. |

**Priority means highest priority, not fastest network response.**

> [!NOTE]
> Configuring multiple stream providers with Priority Mode disabled may increase track discovery time.

## Universal track discovery

Combine tries up to six distinct, nonempty searches based on available metadata:

1. Track title + artist
2. Track title
3. Album title + artist
4. Album title
5. Simplified track title
6. Artist name

For each query, it inspects the default and available non-sort search tabs, with up to three pages per tab. Combine tries the first two distinct queries before opening an album. It prioritizes exact album titles and ranks later results alongside earlier candidates. If none yields playable audio, Combine can inspect up to eight discovered album candidates and search their track listings, when supported by the provider.

### Matching rules

Combine compares normalized complete titles and artist names. Matching ignores case, punctuation, accents, and supported featured-artist credits, while preserving important version labels such as **Acoustic**, **Live**, and **Remix**.

| Metadata request | Audio candidate | Result |
| --- | --- | --- |
| `Evil Deeds` — Eminem | `Evil` — Eminem | ❌ Reject: shortened title |
| `Desires (ft. Future)` — Drake | `Desires` — Drake | ✅ Accept: featured credit |
| `Song (Acoustic)` | `Song` | ❌ Reject: version differs |
| `Song - Live` | `Song (Live)` | ✅ Accept: punctuation differs, version matches |
| `Song` — Artist A | `Song` — Artist B | ❌ Reject: artist differs |

Since v1.0.6, Combine can accept differences in spacing or recognized credits when a valid ISRC matches, artists are compatible and both durations are within three seconds. This exception excludes SoundCloud and protected version labels.

Since v1.0.7, CJK metadata can also use validated localized title aliases, alternate artist spellings, traditional/simplified Chinese normalization, and recognized trailing anime/theme credits. Localized matches require compatible artist and title evidence, durations within three seconds, no conflicting valid ISRCs, and no protected version labels. Cross-script title aliases require a verified ISRC; the existing Latin-only matching rules and SoundCloud safeguards remain unchanged. Android ICU transliteration is available on API 29+; older devices retain the supported matching rules without that conversion. Localized discovery can try extra queries within the existing provider deadline, but unavailable recordings are not substituted with different editions.

Since v1.0.8, ISRC-verified alternate titles learned from one audio provider are shared with the next providers. A provider without ISRC can use that alias, alone or paired with the original title, when artist, duration and version checks also pass. Cross-script artist spellings must be verified equivalent; a bare native-script artist credit can match the Latin credit of the same act only with an exact title, no candidate ISRC, and a duration within three seconds. Album tracks without an artist credit use the album artist for matching. A candidate credited only as `Unknown` (or with no artist) can match an ISRC-verified alternate title when it has no ISRC and its duration is within three seconds. Deferred searches skip album exploration in the last two seconds of the discovery window, and already rejected duplicate candidates are not evaluated again until a new alias is available.

Since v1.0.9, when the metadata provider is also configured as an audio provider, Combine reuses the native streams already present on the metadata track instead of searching the provider again. This keeps the streams resolved from an opened link. Other audio providers still use the normal search.

Matching is based on provider metadata and cannot guarantee the recording behind a stream is correctly labeled.

## Playback fallback and limitations

During audio discovery, Combine can search alternative providers when a higher-priority provider does not return playable streams. Search and track-loading failures are handled without blocking other configured providers.

In Priority Mode, Combine resolves the selected provider directly. With Priority Mode disabled, stream resolution failures may trigger fallback to another configured provider.

**Discovery fallback can handle:** unsuccessful searches, missing tracks, and provider-side failures during audio discovery.

**Discovery fallback cannot handle:** failures during resolution of the selected stream, HTTP errors raised later by Echo's player, expired cached URLs, queue prefetch, unsupported provider features, or incorrect source metadata.

> [!IMPORTANT]
> **Priority Mode resolves the selected provider without switching providers automatically.**
>
> In Priority Mode, if the selected provider fails during `loadStreamableMedia`, Combine reports the error. Users can manually select another available audio source.

> [!NOTE]
> The extension does not receive callbacks for HTTP failures occurring after Echo's player has received a media URL.

## Server and source selection

With Priority Mode enabled, Combine displays providers in the Server menu and their available audio qualities in the Sources submenu.

Alternative providers are searched when selected manually. Source titles and quality values are inherited dynamically from the original provider.

With Priority Mode disabled, matching streams retain the original provider and quality labels.

Actual audio formats depend on the provider. A provider may return audio that differs from its advertised quality.

## Diagnostic Mode (DEV)

Enable **Diagnostic Mode (DEV)** in Combine settings to record selected providers, search queries, tabs, pages, matching candidates, album attempts, and stream results. When no playable streams are found, these details can appear in Echo's error report.

The report distinguishes cache waits (`CACHE_WAIT`) from waits for a Classic search slot (`SLOT_WAIT`). `ISRC_TITLE` records title comparison details for matching recording codes. `LOCALIZED_DISCOVERY`, `LOCALIZED_MATCH`, `LOCALIZED_ARTIST_ALIAS` and `LOCALIZED_ARTIST_QUERY` report localized discovery and matching. `ALIAS_SHARED` reports an alternate title shared between providers. `REJECT` lines include the candidate title, artists, and duration. Discovery failures are classified as `discovery not found` or `configuration`, and deferred search misses are counted separately. `NATIVE_REUSE` reports a metadata track whose native streams were reused without a new search. Classic Mode waits for all configured searches, so slow providers can still delay results.

Open Diagnostic Report to select and copy recent diagnostic logs. Reopen settings to refresh the report.

Disable the mode during normal use. Remove credentials, account identifiers, cookies, and URL tokens before sharing logs.

## Troubleshooting

| Problem | What to check |
| --- | --- |
| No playable audio | Confirm that a separate, enabled audio provider is configured and can play the track directly. |
| Additional provider slots are missing | Configure the previous stream provider slot to reveal the next available slot. |
| Wrong recording | Check the full title, artist, and version labels. |
| Deezer search misses a track | Enable Diagnostic Mode and inspect search and album discovery attempts. |
| Slow skipping | Try Priority Mode; network latency still applies. |
| Playback fails with 403/429 | Check the selected provider and manually select another available audio source if necessary. |
| `GitHub release tag missing` | Confirm a stable release has been published on GitHub with a valid tag. |
| DEV build does not update | Download and import a newer DEV artifact manually. |

Report issues at [GitHub Issues][issues], including Echo and Combine versions, configured providers and order, exact track details, reproduction steps, and relevant redacted errors.

## Build from source

### Requirements

- JDK **21**
- Android SDK Platform **36** and Build Tools **35.0.0**
- Node.js for automation checks
- Git and network access for Gradle dependencies

```bash
git clone https://github.com/thenewgessiko/echo-combine-extension.git
cd echo-combine-extension
git switch main
```

Use `git switch dev` to work on the development branch. Keep the Git history because version codes derive from commit counts.

### Run checks

```bash
bash .github/scripts/test-release-metadata.sh
node .github/scripts/test-autoassign.mjs
bash ./gradlew :ext:check :ext:shadowJar --no-daemon
```

### Build a local debug package

```bash
bash ./gradlew :app:assembleDebug --no-daemon
mkdir -p dist
cp app/build/outputs/apk/debug/app-debug.apk dist/Combine-Local.eapk
```

Local debug builds use Android's debug signing configuration. Signing keys can differ between environments, affecting update compatibility.

## GitHub Actions

| Workflow | Trigger | Purpose |
| --- | --- | --- |
| [`build.yml`](.github/workflows/build.yml) — **MAIN build** | Push to `main`, manual run | Verify and build the stable `.eapk` artifact. |
| [`dev-build.yml`](.github/workflows/dev-build.yml) — **DEV snapshot** | Push to `dev`, manual run | Run tests and build a DEV `.eapk` artifact. |
| [`test.yml`](.github/workflows/test.yml) — **tests** | Manual run | Additional checks and extension JAR build. |
| [`autoassign.yml`](.github/workflows/autoassign.yml) | New/reopened issues and pull requests | Assign unassigned items according to repository configuration. |

**Release publication is manual:** download the stable workflow artifact, extract its `.eapk`, then create a GitHub Release (for example `v1.0.9`) targeting `main` and attach the `.eapk` asset. The workflow does not automatically publish GitHub Releases.

## Credits

Based on the original [Echo Combine Extension by dutixlf](https://github.com/dutixlf/echo-combine-extension).

Fork maintained by **[TheNewGessiko](https://github.com/thenewgessiko)**.

**Made with ❤️ by TheNewGessiko**

[echo]: https://github.com/brahmkshatriya/echo
[issues]: https://github.com/thenewgessiko/echo-combine-extension/issues
[stable-download]: https://github.com/thenewgessiko/echo-combine-extension/releases/latest
[main-runs]: https://github.com/thenewgessiko/echo-combine-extension/actions/workflows/build.yml?query=branch%3Amain
[dev-runs]: https://github.com/thenewgessiko/echo-combine-extension/actions/workflows/dev-build.yml?query=branch%3Adev
[release-badge]: https://img.shields.io/github/v/release/thenewgessiko/echo-combine-extension?label=stable&color=2ea44f
[main-badge]: https://img.shields.io/github/actions/workflow/status/thenewgessiko/echo-combine-extension/build.yml?branch=main&label=MAIN%20build
[dev-badge]: https://img.shields.io/github/actions/workflow/status/thenewgessiko/echo-combine-extension/dev-build.yml?branch=dev&label=DEV%20snapshot
[android-badge]: https://img.shields.io/badge/platform-Android-3ddc84?logo=android&logoColor=white
[jdk-badge]: https://img.shields.io/badge/build-JDK%2021-007396
