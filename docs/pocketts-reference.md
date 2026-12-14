# PocketTS — factual reference (v1.10.0)

A reference description of the open-source Android TeamSpeak client **PocketTS**, assembled from its
public repository (README, CHANGELOG, TRANSLATIONS, DEVELOPING, Android manifest, Gradle files and
selected Kotlin sources such as `ui/Theme.kt`, `proto/TsClient.kt`, and from the project's own pull
request descriptions). Intended use: comparing another TeamSpeak 3 Android client against it.

Everything below is marked with where it came from. Claims I could not confirm from a source are
explicitly marked **unverified**.

---

## 0. Verification status (read this first)

| Item | Status |
| --- | --- |
| Repo, README, CHANGELOG, licence, build config, theme colours, protocol client source | Read directly from `raw.githubusercontent.com` / GitHub API |
| Screenshots (`docs/screenshots/*.png`) | **Not visually inspected.** The sandbox has no direct HTTPS egress (`curl` fails with `SEC_E_NO_CREDENTIALS`, `Invoke-WebRequest` closes the connection), and `web_fetch` only returns text. Visual claims come from `ui/Theme.kt`, the CHANGELOG wording and the PR bodies. The list of screenshot **filenames** was read from the API and is reproduced in §3.5. |
| Google Play listing text, rating, install count | **Unverified.** `play.google.com` returned an empty body (JS-rendered). Only the listing's existence is confirmed, via the README link. |
| Behaviour against a *vanilla TeamSpeak 3* server | **Partially unverified.** See §0.1. |

### 0.1 TeamSpeak 3 vs TeamSpeak 6 — important nuance

The brief calls this a "TeamSpeak 3 client". The project describes itself as **"a free, unofficial
TeamSpeak client for Android, made for TeamSpeak 6 servers"** (README). The truth is in between:

- It speaks **TeamSpeak's own UDP protocol on port 9987**, and identifies to servers as a 3.x client:
  `client_version = "3.?.? [Build: 5680278000]"`, `client_platform = "Linux"`, plus a real
  `client_version_sign` blob (`proto/TsClient.kt`). Servers validate that signature, so this is not
  cosmetic.
- It implements **both** handshakes: the classic ECDH one (`initivexpand` → `beta`/`omega`) **and**
  the newer licence-chain one used by TS5/TS6 clients (`initivexpand2` → `clientek` with a temporary
  key and the server's licence-derived key).
- It carries **TeamSpeak 3 compatibility paths**: `ts3server://` links, TeamSpeak 3 sound packs
  (`settings.ini` + `play("…")`), and file timestamps in **seconds** (TS3) vs **milliseconds** (TS6),
  which its file-transfer code converts (`FileTransfer`, PR #85).
- TS6-only features (WebRTC screen/camera streams, `tmspk.gg` invites, a server-side "default
  channel" behaviour) are layered on top.

Practical reading for a comparison: **it is a TeamSpeak-3-protocol client with TeamSpeak 6 extras**,
and it is positioned/marketed at TS6 servers. No source states that a stock TS3-only server was
tested end-to-end — treat "works on plain TS3 servers" as **unverified but structurally likely**.

---

## 1. Project identity

| Fact | Value | Source |
| --- | --- | --- |
| Repository | <https://github.com/KorppuJauho/pocketts> | GitHub |
| Description | "An unofficial TeamSpeak client for Android" | repo title |
| Author | GitHub user **KorppuJauho** (display name "Jauho"; tip jar `buymeacoffee.com/jauho`) | README, FUNDING.yml |
| Licence | **GNU GPL v3.0** (full GPL-3.0 `LICENSE`, ~35 KB). Name and icon reserved: forks published as their own app must use a different name and icon. | README, LICENSE |
| Package / applicationId | `io.github.korppujauho.pocketts` | `app/build.gradle.kts` |
| Version | `versionName = "1.10.0"`, `versionCode = 12` | `app/build.gradle.kts` |
| Released | Google Play since **November 2026**; GitHub Releases APK + Play bundle | README, CHANGELOG 1.2.0 |
| Distribution | Google Play (no update check) and GitHub Releases (asks GitHub `releases/latest` once a day; can be disabled). Debug builds are a separate app (`.debug`) and can coexist. | README, DEVELOPING |
| Provenance | GitHub Actions builds releases from the tag; APK has a **build attestation** (`gh attestation verify … --repo KorppuJauho/pocketts`). | DEVELOPING, SECURITY |
| Predecessor | Was called **MobileTS6** with a different app id; renamed to PocketTS with a new id in 1.0.0 (Android treats it as a new app). Older PR links still point at `KorppuJauho/mobilets6`. | CHANGELOG 1.0.0, PR #2/#3 URLs |
| Affiliation | Explicitly not affiliated with or endorsed by TeamSpeak Systems GmbH | README |
| Companion docs | `TRANSLATIONS.md`, `DEVELOPING.md`, `CONTRIBUTING.md`, `CREDITS.md`, `PRIVACY.md`, `SECURITY.md`, `AGENTS.md`, `docs/SOUND_PACKS.md`, `docs/TESTING.md`, `docs/play/` | repo tree |
| Open issues (at 2026-12-14) | 2 open issues: #106 "Kotlin Multiplatform for the TeamSpeak protocol, a base for PocketTS on iOS" (enhancement, help wanted) and #40 "Help wanted: push-to-talk with a headset button" | GitHub search API |

### 1.1 Version history highlights

Twelve releases in seven weeks (all dates from CHANGELOG):

| Version | Date | Headline |
| --- | --- | --- |
| 1.0.0 | 2026-10-21 | First release. Renamed from MobileTS6, new app id. Dark "WebTS-like" look, channel tree, voice (Opus), chat + pokes, favourites, identity import/export, screen/camera streams, settings, encrypted secrets. Release APK ~23 MB (vs 86 MB unshrunk). |
| 1.1.0 | 2026-10-22 | Up to 10 pictures per message, save/share pictures, smoother chat, better connect errors, build attestations. |
| 1.2.0 | 2026-10-22 | Admin functions (move/kick/ban), new **UI** settings tab, security-level raise flow, all strings externalised. |
| 1.3.0 | 2026-10-23 | 7 languages; screen-share audio ("Phone sound"); channel editing (drag, rename, type, codec, max users, delete); resizable stream tile, PiP; buttons-at-the-bottom option; PTT button rightmost. |
| 1.4.0 | 2026-10-24 | Channel info window; channel file browser (browse/download/upload/new folder/rename/delete); server **nicknames** (`myclan`) via TeamSpeak's nickname service; `ts3server://`/`teamspeak://` deep links; mute during phone calls; notification buttons. |
| 1.5.0 | 2026-10-28 | **Whisper** (to people/channels); `tmspk.gg` invites; privilege keys; server icons incl. SVG/BMP/ICO. |
| 1.6.0 | 2026-11-02 | Own camera pipeline (flashlight, pinch zoom, tap-to-focus, lens switching, dual camera), **RNNoise** AI noise removal, PTT while watching full-screen stream, debug log, TalkBack work, baseline profile, per-row talk redraw. |
| 1.7.0 | 2026-11-11 | Speaker vs earpiece, favourite **folders**, per-favourite channel + channel password, **Community** page (six public TeamSpeak servers), Czech. |
| 1.8.0 | 2026-11-15 | "Voices play as" Media / Phone call / At your ear; "audio in use" panel in settings; talking with settings open; Portuguese/Polish/Turkish. |
| 1.9.0 | 2026-11-19 | **Multiple identities**; server **groups** editing; "New channel below"; **39 event sounds** in 6 categories + **sound packs**; settings saved instantly (no Save button); Italian/Ukrainian/Arabic/Persian (15 languages); RTL. |
| 1.9.1 | 2026-11-21 | Crash fix: app closed itself on Android 10/11 when the microphone started. |
| 1.10.0 | 2026-12-04 | **Hardware talk button** (volume key, keyboard/remote key, network-radio PTT, works with screen off); short/landscape layouts; `https://ts.example.com` and uppercase `TS3SERVER://` addresses; debug log names the missing permission; no PiP request on devices without small windows. |

---

## 2. Feature list

### 2.1 Connecting

- **Form**: nickname, server address, optional server password. The nickname saved in Settings appears
  in the form immediately; errors show under the header (visible also when connecting from a
  favourite).
- **Address forms accepted** (README, CHANGELOG 1.4/1.5/1.10, `proto/ServerAddress.kt`):
  - host or IP, optionally `host:port` (default port 9987);
  - **DNS SRV** `_ts3._udp.<name>`, then **TSDNS** (`_tsdns._tcp.<domain>`), then the name itself on
    9987 — the order TeamSpeak's own apps use;
  - **TeamSpeak server nicknames** (e.g. `myclan`, no dot) resolved through TeamSpeak's nickname
    service; a name the service doesn't know is retried as a normal address;
  - **Deep links**: `ts3server://`, `teamspeak://` (registered as `VIEW` intent filters in
    `AndroidManifest.xml`, so they open from browsers and other apps), `tmspk.gg/…` invites, and —
    since 1.10 — plain `https://ts.example.com` and uppercase `TS3SERVER://`.
  - A link's **port, server password and channel** are used; a **channel password** and **privilege
    key** in the link are handled with a confirmation (a privilege key grants rights). Links pasted
    into the address field behave the same as opened links; only the server is kept as the address so
    link passwords are never saved with it.
  - Invites are looked up from TeamSpeak's invite service and show the server name and invited
    channel before connecting; expired invites say so.
- **Confirmation before connecting from a link**, and the current server is left first.
- **Reconnect**: automatic after network loss (Wi-Fi ↔ mobile data, dead spot), keeping the chat;
  faster when the network returns. If the server still holds the old session (521-style refusal) it
  retries every 3 s for up to 2 minutes and says why it is waiting. Loss is detected immediately on a
  network change and after ~10 s of server silence otherwise.
- **No public server browser**: the only browsable list is **Community** — TeamSpeak's six public
  community servers, one tap away (CHANGELOG 1.7.0).

### 2.2 Favourites

- Name, address, nickname used there, server password, optional **"Channel to join"** (a name or a
  path like `Games/Lobby`) plus that channel's password, and an **Advanced** section with a per-server
  **file-transfer port**. Passwords are stored encrypted on the phone only.
- **Folders** that fold shut; Edit folder for a folder's name and order; hold-and-drag to reorder,
  also into another folder; removal lives in the edit window.
- One favourite can be marked to **connect automatically when the app opens**.
- The star menu on the server screen switches servers or adds the server you're on.
- A renamed/moved channel is found again on connect; a missing channel or wrong password warns —
  unlike a TS6 server, which silently drops you in the default channel.

### 2.3 Identities

- Created on first use, kept in the format TeamSpeak apps export.
- **Multiple identities** (1.9.0): each has a name and a nickname; the default one is starred; the
  connect form and Edit favourite choose which one connects once there are two or more. An identity's
  window makes it the default, exports it, raises its security level or deletes it.
- **Import** from a pasted string or an `.ini` file exported by another TeamSpeak client; **Export**
  as a `.ini` file (with a warning that the file is "you" on every server); **Wipe** with warning.
- **Security level**: the level is shown; "Raise level" takes a target level with a time estimate,
  uses all but one core, can be stopped and keeps the level reached so far, and keeps the same
  identity (groups/permissions survive). A server demanding a higher level triggers an offer to raise
  and an automatic reconnect.
- Stored with a key in the **Android Keystore**. Android backup/copy-to-new-phone deliberately
  carries nickname/favourites/settings but **not** the identity or passwords.
- If the saved identity cannot be opened the app says so and keeps it rather than minting a new one.

### 2.4 Channel tree

- Server's own order, sub-channels indented, **spacer channels drawn as TeamSpeak draws them**
  (centred, repeated, with lines). Spacer channels are joinable only when
  *Settings › General › "Allow joining spacer channels"* is on (off by default).
- Channels render as **boxes containing the people in them**; each person shows mute, "can't talk
  here" (no talk power) and AFK marks; whoever is talking glows; you carry a **YOU** badge.
- Tap a channel to join; a password channel asks for the password with an optional **"Remember the
  password"** (per server, encrypted, forgettable in *Settings › Advanced › Channel passwords*). A
  user allowed to skip channel passwords is never asked (it tries without, then asks).
- **Channel info** (hold a channel): topic, people count and limit, type, voice codec + quality,
  required talk power, whether it is passworded, description, plus **Join**, **Files**, and — with
  admin functions on — **Edit** and **Arrange**.
- **Editing** (admin toggle on): channels wiggle, drag to move, tap to edit name/description/type
  (permanent, semi-permanent, temporary)/password/codec/quality/max users/parent; Add; Delete with a
  confirmation naming sub-channels and how many people get moved out. "New channel below" on hold.
- **Banners** fill their row, keep their aspect ratio (never stretched), crop on the right with a fade.
- Server icon/banner, TeamSpeak's built-in group shields and group icons are rendered (SVG, BMP and
  ICO all handled).

### 2.5 Voice

- **Codec**: Opus with Android's own encoder/decoder; each packet is one frame tagged with the
  channel's codec — `4` = Opus Voice, `5` = Opus Music (`proto/TsClient.kt`). Talking ends with an
  empty voice packet.
- **Transmission modes**: voice activation (with level and delay), push-to-talk, continuous.
- **Push-to-talk sources**:
  - a round on-screen **"Hold to talk"** button (rightmost of the control buttons, where a thumb
    reaches it; the whisper button appears above it when a whisper list exists);
  - a **floating talk button over other apps** (SYSTEM_ALERT_WINDOW; hold to talk, drag to move);
  - **hardware talk button** (1.10, formerly "Volume buttons are push-to-talk"): press a volume key,
    a keyboard/remote key, or a network radio's PTT button to bind it. With a radio PTT it also works
    with the screen off or another app in front, and its click is not passed on;
  - the **headset button** (one press starts, next stops) — implemented but flagged by the author as
    untested hardware (issue #40).
- **Whisper** (1.5.0): put people or a channel on a whisper list; "Hold to whisper" talks only to
  them, in any activation mode; incoming whispers are coloured and labelled; the list lasts until
  disconnect. Up to 255 channels and 255 clients per whisper (protocol limit in `TsClient.kt`).
- **Microphone processing**: noise removal, echo cancellation (tied to phone-call audio mode),
  automatic gain, and optional **AI noise removal (RNNoise)** — Xiph's neural network built from
  source via NDK, off by default, about a tenth of a core.
- **Playback**: "Voices play as" Media / Phone call / At your ear; loudspeaker vs earpiece;
  "Use connected headphones"; the earpiece turns the screen off at the ear like a phone call. A
  "Audio in use" panel reports what Android actually reports (route, mic) while connected.
- **Per-person volume** 0–200 %, kept per person.
- **Keeps working with the screen off** or another app in front (foreground service with
  `mediaPlayback|microphone|camera|mediaProjection`). The connection notification carries
  **Mute/Unmute**, **Sound off/on** and **Disconnect**.
- **During phone calls**: mic and sound (and a watched stream's audio) go off, and a shared stream
  pauses; they come back afterwards (your own mute state is preserved). Can be turned off in Settings.
- Settings shows whether audio is media or call, the real output device and the real microphone.

### 2.6 Text chat

- **Channel chat and private chats** only — **no server chat** ("the TeamSpeak 6 app has none",
  CHANGELOG 1.0.0). Tabs per channel/private conversation with unread marks and red dots.
- Times and names; tappable links; `**bold**`-style marks plus TeamSpeak's own `[b]`, `[URL]` tags.
- Join/leave/move lines worded like the TeamSpeak app ("Alex joined coming from Gaming").
- **Pictures**: up to 10 at once from gallery or camera, shown in a row above the message box and
  removable; sent as one message each, words on the first; tap for a full-screen viewer with zoom,
  **Save** (to `Pictures/PocketTS`) and **Share**.
- **History on the phone**: channel chats, private chats (keyed by the other identity) and join/leave
  lines, per server, encrypted, **max 90 days / 300 lines per conversation**, older lines dropped.
  Pokes are not kept. "Clear chat history" in Settings. Chat history is not something the server can
  give you, so this is local-only by design.
- **Pokes** arrive as dismissible cards; pokes and private messages become notifications when the app
  is not on screen.
- **Notifications**: connection notification with buttons; poke/PM notifications.
- **Sound notifications**: 39 events in six categories (Connection; People in your channel; Chat and
  pokes; Your buttons and status; Channels and groups; Streams), each switchable, each with
  **Listen**; a custom **sound pack** (folder, `.zip` or `.ts3_soundpack`) can replace the built-in
  tones — TeamSpeak 3 packs (`settings.ini`, `play("…")`) and TS5/TS6 packs (files named after
  events) both work; limits 20 MB / 5 MB per file / 300 files. PocketTS ships no pack and downloads
  none.

### 2.7 Files and channel admin

- **Channel file browser** (full screen): folders first with type icons, sizes and dates in the phone's
  format; path with up/back and Refresh; **Download** via Android's Save dialog with progress and
  Cancel (partial files cleaned up); **Upload** into the open folder; **New folder**; hold a
  file/folder for **Rename** / **Delete** (always confirmed; a folder goes with its contents; a name
  clash asks before replacing).
- A password channel's files need its remembered password (sent hashed, like the join).
- Admin (behind *Settings › UI › Show admin functions*, **off by default**): **Move** (to any channel,
  admins need no channel password), **Kick** (from channel or server, with a reason the target sees),
  **Ban** (10 minutes to permanent, with reason; covers identity **and** IP; removes at once),
  **Groups** (server groups and the channel group, with the server's own icons; groups beyond your
  permissions greyed out), plus channel create/edit/delete/arrange described above.
- Without permission the app says "You don't have permission to …" instead of the server's raw error.

### 2.8 Streams (TeamSpeak 6 feature)

- **Watch**: a WATCH box over the channel list in your channel, with the streamer's audio on/off and
  volume, a resizable tile (drag the handle; remembered; starts at ≤40 % of the screen), full screen
  oriented to the picture, and a **small window over other apps** (PiP / player button; closing it
  stops watching). Paused streams say "Paused" instead of "Connecting…".
- **Share**: screen or camera; 480p / 720p / 1080p; front/back flip mid-share; **both cameras at
  once** where the phone allows (back big, front small, Swap to exchange); flashlight; pinch zoom
  (double-tap back to 1×; sub-1× reaches the ultra-wide on phones whose lenses cooperate); tap to
  focus/expose; per-lens switching; a **ring light** (full brightness + white frame) for the front
  camera; preview shows exactly what viewers see and stays upright however the phone is held.
- **Audio**: "Stream sound" for camera streams (your mic, echo removed, quiet while muted or talking in
  the channel); "Phone sound" for screen shares (what the phone plays, on by default, some apps
  excluded, channel voices and watched streams excluded so nobody hears double). Cannot capture phone
  sound while watching a stream.
- Streams use TeamSpeak's own **STUN** servers plus an optional **TURN relay** configured in
  *Settings › Advanced*; video is WebRTC (H.264 for compatibility with the TeamSpeak app).

### 2.9 Settings and languages

- Settings is a full-screen dialog with tabs **General, Playback, Capture, UI, Advanced** (UI tab added
  in 1.2.0). Reachable from the server screen's gear *and* before connecting.
- **No Save button** since 1.9.0 — every change is kept as it is made; Save & Apply is gone. Only the
  language keeps an Apply (it redraws the app), and turning the debug log off asks first.
- **General**: nickname, profile picture (fitted into 320×320, removed on request), Identities,
  hardware talk button, keep screen on, mute during calls, update check, clear chat history, allow
  joining spacer channels, connect automatically.
- **Playback**: voices play as, output device, volume + test sound, per-event sound notifications,
  sound pack and its volume.
- **Capture**: microphone volume, activation mode and threshold with a live level meter, noise
  removal, echo cancellation (phone-call mode), automatic gain, AI noise removal (RNNoise).
- **UI**: show admin functions, buttons at the bottom, language.
- **Advanced**: identity (raise level, wipe/export/import), channel passwords, relay (TURN) server,
  debug log (**off by default**, scrubbed of addresses/names/messages/keys, Share/Delete, never sent
  automatically), update channel details.
- **15 languages**: English, Finnish, German, Spanish, French, Italian, Portuguese (Brazil), Polish,
  Turkish, Simplified Chinese (Hans), Russian, Ukrainian, Czech, Arabic, Persian. Arabic and Persian
  mirror the whole UI (**RTL**), but the button bar keeps its order so push-to-talk stays on the right.
  TeamSpeak's own vocabulary follows the TeamSpeak 5 client's translations. Most translations are
  AI-made and not yet native-reviewed (TRANSLATIONS.md).

---

## 3. UI structure and visual style

### 3.1 Screens

1. **Connect screen** (app entry). Header with the app icon and name; a **Connect** panel (nickname,
   address, server password, Connect) with tabs/panels for **Favourites**, **Connect** and
   **Community** (1.10 turns them into tabs on short screens; a swipe works too); favourites in
   foldable folders; a collapsed "Connect and Community" bar; an update card when a newer GitHub
   release exists; a gear to Settings. Errors appear under the header.
2. **Server screen** — the main screen. Slim header: server icon + server name (tap → server info),
   star (favourites/server switcher), gear (settings), disconnect icon. Below it a **control bar**:
   microphone on/off, sound on/off, share, and the round push-to-talk button rightmost. A **Channels /
   Chat** switch selects the body: the channel tree, or the chat. With "buttons at the bottom" the
   bar moves under the body, the round talk button floats above it, and everything steps aside while
   you type in the chat.
3. **Chat panel** — conversation tabs (channel + private), unread dots, message list with day
   separators, composer with attach/picture and Send.
4. **Settings dialog** — five tabs (General, Playback, Capture, UI, Advanced), grouped rows with ⓘ
   explanations behind an info icon.
5. **Popups / sheets** — person menu (volume for you, **Poke**, Whisper, Chat, and with admin: Move,
   Kick, Ban, Groups), channel info, channel edit, channel delete, channel location, new channel, new
   channel below, favourite editor, identity list/new identity, invite, link confirmation, files,
   files upload, files delete, files password, groups, server info, raise level, pokes.
6. **Full-screen windows** — file browser; stream full screen; identity window.
7. **Overlays** — the floating round talk button over other apps; the small stream window over other
   apps; foreground-service notification.

Navigation is **not** a bottom tab bar of top-level destinations: it is a single-screen app
(connect ⇄ server) with a Channels/Chat segment, sheets for detail, and a modal settings dialog.

### 3.2 Visual language

- **Platform**: Jetpack Compose with **Material 3** (`androidx.compose.material3`,
  `material-icons-extended`). Android 13+ themed (monochrome) launcher icon; a matching notification
  icon; the header shows the app icon too.
- **The look is deliberately copied from WebTS**, TeamSpeak's web client: "the app's colours… The
  defaults are WebTS's, so the app looks like the web client" (`ui/Theme.kt`), and PR #2 is titled
  "*Server names, and WebTS's look*": "WebTS's colours and header… the server box, with the channels as
  boxes and the people inside them… **YOU** badge, a blue glow and a green avatar ring for whoever is
  talking… marks for mute, "can't talk here" and AFK… spacers drawn as TeamSpeak draws them".
- **Dark only.** The single shipped palette is dark and there is no theme picker in the documented
  settings tabs. The colour layer does take a theme object and carries a `light` flag used only to
  flip Android's system chrome, so a light theme looks *prepared for* but not shipped (**unverified**:
  I did not read `SettingsDialog.kt` in full).
- **Corners and shapes**: `CircleShape` for round controls (mic, sound, talk, whisper, share) and
  people's pictures; `RoundedCornerShape(50)` pills for buttons and labels; rounded rectangles for
  cards, sheets and popups (the shape layer is themeable and would allow square corners).
- **Pictures**: Coil (compose, gif, svg, okhttp) — avatars, channel/server icons (mostly SVG on TS6),
  banners, chat pictures including animated ones. Video and pictures keep their own black/white and are
  not part of the theme.
- **Depth**: shadows are minimal; separation comes from a slightly lighter panel on a near-black page,
  hairline borders at ~5–10 % white, and a dark 1 px separator under headers.

### 3.3 Colour palette (verbatim from `ui/Theme.kt`)

| Token | Hex | Used for |
| --- | --- | --- |
| page | `#121212` | window background |
| header | `#1A1B1E` | top bar |
| panel | `#2B2D31` | channel-tree and chat boxes |
| card | `#1E1F22` | control bar, channel boxes, panel headers |
| input | `#383A40` | text fields |
| separator | `#111214` | line under headers, level-meter track |
| brand | `#00A8FC` | PocketTS blue |
| accent | `#3B82F6` | accent |
| accentFill | `#2563EB` | filled buttons (dark enough for white text) |
| talking | `#38BDF8` | talking glow |
| sender | `#93C5FD` | message sender names |
| you | `#C084FC` / border `#A855F7` | the YOU badge |
| whisper | `#F59E0B` | whisper button, whisper list, whisperers |
| afk | `#FDE047`, bg `#33EAB308` | AFK mark |
| share | `#23A559` / text `#4ADE80` | sharing bar (green) |
| watch | `#15803D` | WATCH button (dark enough for white letters) |
| talkHeld | `#EB0E7490` | round talk button while held |
| talkButton | `#C71E1F22` | floating talk button |
| red | `#EF4444`, redButton `#DA373C`, redText `#F87171` | delete/stop/errors |
| green | `#22C55E` | success, avatar ring when talking |
| amber | `#F59E0B`, lit `#FBBF24` | warnings, camera light |
| text | `#DBDEE1` | body text |
| title | `#F2F3F5` | headings |
| muted | `#9AA1AA` | secondary text (deliberately lighter than WebTS's for 4.5:1 contrast) |
| placeholder | `#8E9297` | input hints, default avatar figure |
| avatar | `#3F4147` | behind a person with no picture |

Popups have their own palette: a vertical gradient `#31333A → #24252A`, a 10 % white edge, faint
fields, and a grab handle — i.e. bottom sheets that rise and fade.

### 3.4 Distinctive elements worth copying

- Channels as **boxes** with the people inside, not an indented list with a separate user list.
- **Talking** = avatar ring + glow in `#38BDF8`; the whole row is not re-laid-out (only the row
  redraws — a documented performance fix).
- **YOU** badge in purple on your own row.
- Marks inline on a person's row: mic-muted, "can't talk here" (no talk power), AFK (with message).
- The **round hold-to-talk button**, rightmost in the control bar, duplicated as a draggable floating
  button over other apps, with a "held" state colour.
- **WATCH** green button + stream tile with its own volume and a resize handle; green **sharing bar**
  with a live dot and round buttons.
- **Whisper** amber accents and a dedicated hold button that only appears when a list exists.
- Wall of **pill buttons** in sheets, with a list of actions rather than a grid of icons (1.9.0
  "tidier menus").
- **Short screens** (phone sideways, small radio landscape): server buttons become a left column,
  Connect gets tabs, Settings puts its tabs on the left — the channel tree/chat keep their height.
  This is a real differentiator for radio/rugged devices.

### 3.5 Screenshot inventory in the repo

`docs/screenshots/` (Roborazzi-generated with example data via `scripts/dev.sh screenshots`;
`docs/screenshots/play/` holds the Play listing images and `social-preview.png` the GitHub card):

`overview.png`, `server.png`, `server-connecting.png`, `connect.png`, `connect-identities.png`,
`chat.png`, `chat-buttons-at-bottom.png`, `buttons-at-bottom.png`, `poke.png`, `whisper.png`,
`stream-watching.png`, `stream-full-screen.png`, `stream-sharing.png`, `channel-banners.png`,
`channel-editing.png`, `settings-general.png`, `settings-playback.png`, `settings-capture.png`,
`settings-ui.png`, `settings-identities.png`, `settings-sound-events.png`, `settings-sound-pack.png`,
`popup-favourite.png`, `popup-invite.png`, `popup-link.png`, `popup-identity.png`,
`popup-identity-new.png`, `popup-groups.png`, `popup-channel-info.png`, `popup-channel-edit.png`,
`popup-channel-location.png`, `popup-channel-new.png`, `popup-channel-new-below.png`,
`popup-channel-delete.png`, `popup-files.png`, `popup-files-upload.png`, `popup-files-delete.png`,
`popup-files-password.png`, `short-phone-connect.png`, `short-phone-settings.png`,
`short-phone-sideways.png`, `short-radio-*.png` (connect, connect-form, channels, chat, more,
settings), `rtl-connect.png`, `rtl-server.png`, `rtl-chat.png`, `rtl-settings.png`, `app-icon.png`.

The app icon: "a headset peeking out of a blue pocket", with a one-colour version for Android's themed
icons and a matching notification icon (CHANGELOG 1.0.0).

---

## 4. Technical notes

| Topic | Fact | Source |
| --- | --- | --- |
| minSdk | **29** (Android 10) — README says "Android 10 or newer" | `app/build.gradle.kts` |
| targetSdk | **36** | same |
| compileSdk | 37, minor API level 2 (comment: newer Compose needs ≥ 37.1) | same |
| Language / UI | **Kotlin 2.4.21**, Jetpack **Compose** + **Material 3**, AGP 9.5.3 | `libs.versions.toml` |
| Architecture split | Two Gradle modules: **`tsproto/`** = the TeamSpeak connection in **plain Kotlin** (no Android): packets, encryption, commands, model, chat, file transfer, streams; **`app/`** = Android app (Compose UI, voice, streams, settings, favourites). Most tests live in `tsproto`. | `DEVELOPING.md` |
| Protocol library | **Its own, hand-written Kotlin.** The module is *named* `tsproto` but is the project's own code — **not** the C++ `tsproto` library, and not `ts3j`/`libts3client`. UDP, port 9987, packet types INIT/VOICE/VOICE_WHISPER/COMMAND/COMMAND_LOW/PING/PONG/ACK/ACK_LOW; 5-byte C2S / 3-byte S2C headers; **EAX** encryption with per-packet key/nonce derivation, 8-byte MAC; flags for fragmented / new-protocol / QuickLZ-compressed / unencrypted; **QuickLZ** decompression; in-order command delivery with a 1024-packet receive window and duplicate suppression; resend after 1 s, give up after 30 s; silence timeout 10 s; ping every 1 s. | `proto/TsClient.kt`, `proto/Crypto.kt`, `proto/QuickLz.kt` |
| Handshakes | Classic ECDH (`initivexpand`, identity α/β/ω) **and** the newer licence-chain handshake (`initivexpand2` → `clientek` with a temporary key + proof), plus the security-level puzzle `y = x^(2^level) mod n`. Identity: **Ed25519**, 64-byte public key, `hwid`, `client_key_offset`. | `proto/TsClient.kt`, `proto/Identity.kt`, `proto/Ed25519.kt`, `proto/License.kt` |
| Voice | Opus; codecs 4 (Opus Voice) / 5 (Opus Music); whisper packet layout = packet id (2) + codec + channel count + client count + 8-byte channel ids + 2-byte client ids + frame | `proto/TsClient.kt` |
| Native libs | Two ABIs only: **arm64-v8a, armeabi-v7a**. Native code: **RNNoise** (`app/src/main/cpp/rnnoise_jni.c` + CMake, downloaded and built at compile time) and **WebRTC** (`io.github.webrtc-sdk:android` 150.7871.09) for streams. NDK **29.0.14206865**, CMake 3.31.5. | `app/build.gradle.kts`, `cpp/CMakeLists.txt` |
| Sizes | Release APK ~23 MB shrunk (86 MB unshrunk); debug/test build is a separate app id | CHANGELOG 1.0.0 |
| Other deps | Coil 3.6.3 (compose/gif/svg/network-okhttp), Robolectric 4.18.1 + Roborazzi 1.80.0 for screenshot tests | `libs.versions.toml` |
| Permissions | INTERNET, ACCESS_NETWORK_STATE, WAKE_LOCK, RECORD_AUDIO, MODIFY_AUDIO_SETTINGS, CAMERA, POST_NOTIFICATIONS, SYSTEM_ALERT_WINDOW (floating talk button), foreground service types mediaPlayback/microphone/camera/mediaProjection | `AndroidManifest.xml` |
| Storage of secrets | Identity + passwords (server, favourites, channel, relay) encrypted with a key held in the **Android Keystore**; excluded from backups; chat history encrypted with the same key | CHANGELOG 1.0.0/1.6.0 |
| Build | Everything in Docker (`scripts/dev.sh` with `image`, `test`, `apk`, `screenshots`, `release`), so no local JDK/SDK needed. A warning-as-error **NewApi lint** rule exists because 1.9.0 crashed on Android 10/11 (#168). Baseline profile compiled ahead of time. | DEVELOPING, `build.gradle.kts` |
| Testing | Unit tests, screenshot tests (Robolectric/Roborazzi), plus `scripts/dev.sh it` which connects two clients to a **real** server and checks mutual visibility, moves, audio, chat and clean exit; `scripts/dev.sh viewer up` runs WebTS + headless Chromium to verify streams and measure latency. | DEVELOPING |
| Codebase size | `Session.kt` ~87 KB, `ServerScreen.kt` ~50 KB, `SettingsDialog.kt` ~70 KB, `StreamEngine.kt` ~54 KB, `ConnectScreen.kt` ~46 KB — a large, monolithic-Compose app rather than a multi-module architecture. | repo tree sizes |
| Known limitation | **No myTeamSpeak**: no 1:1 voice calls, no group chats, no pictures shared through myTeamSpeak by the TeamSpeak app. | README |
| Known limitation | **Pictures cannot go to TeamSpeak's picture service**; they are uploaded to the channel's files (folder `/PocketTS`) and therefore need file-upload permission in that channel. TeamSpeak app users see them normally. | README |
| Known limitation | No server chat. No public server browser beyond the six Community servers. No light theme documented (see §3.2). Android-only; iOS exists only as an open KMP proposal (#106). | CHANGELOG, issue #106 |
| Known limitation | The GitHub build contacts GitHub once a day for updates (opt-out); the Play build doesn't. Debug log is off by default and never uploaded automatically. | README, PRIVACY |

---

## 5. What a clone / reimplementation typically gets wrong

Drawn from the problems PocketTS itself hit and fixed (each line is a real changelog entry or PR
note) — these are the traps a second implementation tends to walk into.

**Protocol**

1. **Passwords must be hashed in the protocol, not sent in the clear** — server password and channel
   password are hashed (`Crypto.hashPassword`), and a password channel's file listing needs the same
   hashed password or the server answers `781`.
2. **Two handshakes, not one.** Implementing only the old `initivexpand` (ECDH) path fails on modern
   servers that use `initivexpand2` (licence chain + temporary key + `clientek` proof), and vice
   versa.
3. **`client_version` is signed.** `client_version_sign` must accompany the version string, and
   `hwid`/`client_key_offset` are expected too.
4. **Security levels.** The `x^(2^level) mod n` puzzle is real work; a clone that ignores it cannot
   join servers requiring a raised level, and a naive "just raise it" UX that mints a new identity
   loses the user's groups.
5. **16-bit packet ids wrap.** PocketTS tracks a *generation* per packet type and, if a packet does not
   decrypt, retries with the next generation rather than guessing from id order. Clones usually get
   packet reordering/duplication wrong here.
6. **Ordering, ACKs, fragmentation, compression.** Commands must be applied strictly in sequence, each
   once, across fragments and QuickLZ-compressed packets, with resends and a bounded receive window.
7. **Flood limits.** The server answers "client is flooding" with a wait; the right response is to
   re-send that one command after the requested delay, not to drop it or hammer it.
8. **End-of-talk is an empty voice packet**, and the codec byte must match the channel's codec.
9. **Timestamps differ by server generation**: file `datetime` is milliseconds on TS6 and **seconds**
   on TS3.
10. **Empty folder is an error, not a result**: `1281` ("database empty result set") means "no files",
    not failure. A missing folder is a different code (`2051`).

**Connection UX**

11. **The server may refuse you because your identity is still online** (error `521`). The fix is a
    patient retry loop (3 s, up to ~2 min) with a reason, not an error dialog.
12. **Detect loss fast**: hook Android's network callbacks (immediate) *and* keep a ~10 s silence
    timeout. Waiting for a TCP-style timeout leaves the user talking to nobody.
13. **Server names are not DNS names.** The resolution order is SRV `_ts3._udp` → **TSDNS**
    (`_tsdns._tcp`) → plain name on 9987, plus TeamSpeak's nickname service for dot-less names.
14. **Address parsing is a swamp**: `host`, `host:port`, IPv6, `ts3server://`, `teamspeak://`,
    `tmspk.gg` invites, `https://…`, uppercase schemes. A favourite must remember the nickname, the
    password, the target channel and an optional non-default file-transfer port.
15. **A "channel to join" must survive renames and moves**, and a wrong channel password must warn
    instead of silently landing in the default channel.

**UI**

16. **Channels are boxes with people inside**, not two separate panes; talking is signalled by a ring
    and a glow, plus a purple YOU badge, mute / no-talk-power / AFK marks on the row, and spacers
    rendered as TeamSpeak renders them.
17. **Keep the server's channel order**, even when an admin elsewhere adds or moves a channel between
    others; don't sort locally. Local sorting is the classic bug.
18. **Redraw only the row that changed** when someone starts/stops talking; redrawing the tree (or the
    chat) is what makes busy channels melt phones. PocketTS explicitly fixed both.
19. **Don't let the keyboard hide the composer**: control buttons and the Channels/Chat switch step
    aside while typing, and an attached picture shrinks.
20. **The PTT button belongs where the thumb is** (rightmost), must have a clear held state, must
    survive full-screen video, and should exist as a floating overlay for other apps — plus volume
    keys and radio PTT buttons.
21. **Handle short/landscape screens** (phones sideways, network radios): move navigation to columns
    and keep the channel list height; this is where most mobile TS clones break.
22. **RTL must not mirror the button bar** — Arabic/Persian users still need PTT on the right.
23. **Don't show raw server error numbers**; map them to localised sentences ("You don't have
    permission to …", "Couldn't connect: no answer from the server. Check the address and port.").
24. **Notifications are part of the product**: mute/sound/disconnect buttons on the connection
    notification, poke and PM notifications off-screen.

**Audio (Android-specific)**

25. **Echo cancellation only really works in call audio mode**; choosing "phone call" fixes echo but
    breaks Bluetooth mics and can silently route to the earpiece. Re-assert the loudspeaker after
    audio starts, and report the *actual* route/mic to the user.
26. **Mute during phone calls** and pause a shared stream so viewers don't see/hear the call.
27. **Foreground service types** must be declared (microphone/camera/mediaProjection/mediaPlayback) or
    the OS kills voice with the screen off.
28. **Pictures**: TS6's picture service is not available — pictures ride the channel's file transfer
    (so the user needs upload rights), must be stripped of ICC profiles and re-saved in sRGB, and must
    be downscaled to fit the server's avatar limit (200 KB default, down to 96×96) before giving up.
29. **Chat history lives on the phone only** (encrypted, capped); there is nothing to fetch from the
    server.

---

## 6. One-paragraph summary for comparison

PocketTS is a GPL-3.0, single-author, Compose/Material-3 Android client (Android 10+, arm64/armeabi)
that reimplements TeamSpeak's UDP protocol from scratch in plain Kotlin (`tsproto` module), speaks
TeamSpeak 3's wire protocol while being marketed at TeamSpeak 6 servers, and pairs that with TS6-only
WebRTC screen/camera streaming. Its UI is a deliberate imitation of TeamSpeak's WebTS web client — a
near-black page (`#121212`) with `#2B2D31` panels, a slim header, a control bar whose rightmost item is a
round push-to-talk button, a channel tree where each channel is a box holding its occupants, a purple
YOU badge, blue "talking" glows, a Channels/Chat segment, sheets for every detail (person, channel,
files, favourites, identity, groups, invite) and a five-tab Settings dialog that saves as you type. It
carries far more than the usual MVP: multiple identities, whisper lists, RNNoise, sound packs, a
debug-log pipeline, per-server audio routing, radio-PTT support and fifteen languages.

## 7. Sources

- <https://github.com/KorppuJauho/pocketts> — README, CHANGELOG, TRANSLATIONS, DEVELOPING, CREDITS, PRIVACY, SECURITY, AGENTS
- Raw sources: `app/build.gradle.kts`, `gradle/libs.versions.toml`, `app/src/main/AndroidManifest.xml`,
  `app/src/main/kotlin/io/github/korppujauho/pocketts/ui/Theme.kt`,
  `tsproto/src/main/kotlin/io/github/korppujauho/pocketts/proto/{TsClient,Commands}.kt`
- Pull request descriptions: #2 (WebTS look, server names), #3 (chat/pokes/person menu/server info),
  #85 (file browser, protocol notes), #157 (sound events and packs)
- Issues: #106 (KMP/iOS), #40 (headset button)
- <https://play.google.com/store/apps/details?id=io.github.korppujauho.pocketts> (existence only)
