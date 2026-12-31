<div align="center">
  <img src="assets/logo.webp" alt="" width="144" height="144">
  <h1>Utaru Mobile</h1>
</div>

---

> [!NOTE]
> Utaru Mobile is in active development. Bugs and outdated settings can affect existing installations. Use **Settings → Security → Reset permissions** to clear saved project approvals.

---

Utaru Mobile is a native Android client for managing self-hosted [Utaru](https://github.com/yrmuq/utaru) workspaces, AI coding chats, and automations from a phone or tablet. Built with `Kotlin` and `Jetpack Compose`, it connects directly to the Utaru v1 owner API over `HTTPS` and `WSS` without `WebView`, browser engines, or terminal emulation.

<table align="center"><tr><td align="center"><img src="assets/screenshot-dark.webp" alt="Dark Theme"><br>Dark Theme</td><td align="center"><img src="assets/screenshot-light.webp" alt="Light Theme"><br>Light Theme</td></tr></table>

---

## Features

- **Encrypted multi-server access:** Switch between multiple Utaru servers with revocable device bearer tokens (`utn_`) encrypted in Android Keystore (`AES-GCM`), automatic sliding expiry, explicit token rotation, optional `TOTP` two-factor authentication, and biometric app lock.
- **Offline cache & live sync:** Read cached server snapshots, conversation history, and local drafts offline from a server-scoped `Room` SQLite database while active chats stream live over `/ws/v1/events` with automatic reconnect and foreground read-state synchronization.
- **Native chat workspace:** Stream Antigravity and Codex turns with native `CommonMark` Markdown rendering (tables, task lists, strikethrough, inline authenticated images, and copyable code blocks), file and camera attachments, shared skills, editable message queues, inline provider and Vault approval cards, scheduled messages, subagent inspection, and voice input (`System` Android speech recognition or Whisper API).
- **Bots & GitHub Projects:** Create, edit, and monitor multi-task bots directly on device, and switch the sidebar to **Projects** to inspect repository summaries, Issues, Pull Requests, and Actions runs/jobs with pull-to-refresh.
- **Full owner administration:** Manage accounts, CLI updates, project settings and diffs, chat recovery, Vault integrations (`GitHub`, `MCP`, `SSH`, and secrets), shared skills and plugins (including archive import and file editing), outbound `Xray` proxy profiles, and the security journal without opening a web browser.
- **Background notifications & sound alerts:** Receive task and approval alerts with direct chat deep-linking via **Direct** (built-in background service), **ntfy**, or dynamically initialized **Firebase Cloud Messaging**, plus configurable per-event chat sounds and volume controls.
- **Adaptive themes & localization:** English and Russian interface with built-in `Dark`, `Light`, and `Silver` themes, system theme sync with separate light/dark pairs, custom server `INI` themes with a live 26-token editor, and Android 12+ Material You light/dark theme export.
- **Android integration:** Receive files and text from other apps via the Android Share sheet and open two chats side by side on tablets with resizable Split View.

---

<details>
<summary><h2>Controls &amp; Shortcuts</h2></summary>

| Input | Action |
| --- | --- |
| **Chats** / **Projects** in the top bar | Switch the workspace between the account/chat tree and the connected GitHub repository browser. |
| Filter funnel beside **Chats** / **Projects** | Toggle cross-account, subagent, and archived chats in **Chats**, or switch archived and shared repository filters in **Projects**. |
| **+** in the top bar | Create a new account, project, project list, or bot. |
| Shield / Gear icons in the top bar | Open the security journal (filtered by account, project, or integration) or full-screen **Settings**. |
| Pull down at the top of the sidebar | Open or close and clear the sidebar search bar. |
| Tap an account, list, or project row | Expand or collapse its nested projects or chats. |
| Long-press an account, list, project, or chat | Open contextual actions (edit, reorder up/down, rename, archive/restore, project diff, or delete). |
| Hold a Codex usage badge for 1 second | View and redeem available saved usage resets for that account. |
| Pull down inside a GitHub repository | Refresh Issues, Pull Requests, and Actions runs from the server. |
| **+** in the chat composer | Attach files, photos, or camera captures, insert shared skills, schedule a message, or pick provider commands. |
| Model / Reasoning / Mode pills in the composer | Switch provider options for the next turn without leaving the chat. |
| Two-tap timer pill above the composer | First tap expands **Stop**; second tap interrupts the active turn. Scrolling or typing collapses the pill automatically. |
| Tap an image in a draft or chat | Open the fullscreen swipeable gallery with pinch-to-zoom and original download. |
| **System Back** | Dismiss overlays, search, pickers, or menus step by step before returning from an open chat to the sidebar. |
| Share from another Android app | Send shared text, images, or files directly into an Utaru chat draft. |
| Tablet Split View handle | Open a second chat or subagent beside the active conversation and drag the divider to resize panes. |

Active chats disconnect their live stream cleanly when returning to the phone sidebar while background tasks continue on the server. Deleting an account or project requires typing its exact name to confirm.

</details>

---

## Installation &amp; Usage

### Architecture &amp; Format Support

| Architecture | Status |
| --- | --- |
| `arm64-v8a` | ✅ |
| `x86_64` | ✅ |

Requires Android 8.0 (`API 26`) or newer and a reachable Utaru server exposed over `HTTPS` and `WSS` (reverse proxy to port `7681` with WebSocket upgrade and `Authorization` header forwarding).

### Release Scheme

Manual releases follow the most significant program change since the previous stable release: breaking changes increment the major version, backward-compatible features increment the minor version, and fixes increment the patch version. Eligible dependency and security updates can also ship as weekly patches.

Signed APKs are published on GitHub Releases and are compatible with [Obtainium](https://github.com/ImranR98/Obtainium). See the [latest stable release](https://github.com/yrmuq/utaru-mobile/releases/latest) and [all releases](https://github.com/yrmuq/utaru-mobile/releases).

### Android APK

1. Download the signed `Utaru-<version>.apk` from the [latest stable release](https://github.com/yrmuq/utaru-mobile/releases/latest) or track releases in Obtainium. The same APK supports both architectures.
2. Open Utaru Mobile, enter your Utaru server `HTTPS` URL, and sign in with your owner credentials (plus `TOTP` code if enabled).
3. Manage additional servers under **Settings → Main → Servers**, optional biometric app lock and active device tokens under **Settings → Security**, and background delivery (`Direct`, `ntfy`, or server-configured `Firebase Cloud Messaging`) under **Settings → Notifications**.

Development builds use the `io.github.yrmuq.utaru.mobile.dev` application ID so they can be installed alongside stable builds without overwriting data. Cleartext `HTTP` and `WS` connections are intentionally rejected.

---

## License &amp; Attribution

Utaru Mobile is licensed under [`GPL-3.0`](LICENSE). Bundled font license notices are stored in [`app/src/main/assets/fonts/JetBrainsMono-OFL.txt`](app/src/main/assets/fonts/JetBrainsMono-OFL.txt) and [`app/src/main/assets/fonts/FiraCode-OFL.txt`](app/src/main/assets/fonts/FiraCode-OFL.txt).

| Component | Upstream | License | Integration Details |
| --- | --- | --- | --- |
| Jetpack Compose / Material 3 | [androidx/androidx](https://github.com/androidx/androidx) | `Apache-2.0` | Native Android UI toolkit and Material 3 components. |
| AndroidX Room | [androidx/androidx](https://github.com/androidx/androidx) | `Apache-2.0` | Local SQLite cache for server snapshots, chat history, and drafts. |
| AndroidX Biometric | [androidx/androidx](https://github.com/androidx/androidx) | `Apache-2.0` | System biometric and device-credential app lock. |
| AndroidX Emoji2 | [androidx/androidx](https://github.com/androidx/androidx) | `Apache-2.0` | Bundled emoji font support across Android versions. |
| OkHttp | [square/okhttp](https://github.com/square/okhttp) | `Apache-2.0` | `HTTPS` API client and `WSS` event streams. |
| Coil | [coil-kt/coil](https://github.com/coil-kt/coil) | `Apache-2.0` | Authenticated image loading and gallery rendering. |
| commonmark-java | [commonmark/commonmark-java](https://github.com/commonmark/commonmark-java) | `BSD-2-Clause` | Native Markdown parsing with GFM tables, strikethrough, and task lists. |
| JEmoji | [felldo/JEmoji](https://github.com/felldo/JEmoji) | `Apache-2.0` | Emoji catalog and English/Russian search metadata for the emoji picker. |
| Firebase Cloud Messaging | [firebase/firebase-android-sdk](https://github.com/firebase/firebase-android-sdk) | `Apache-2.0` | Optional push notification delivery initialized dynamically from server config. |
| JetBrains Mono | [JetBrains/JetBrainsMono](https://github.com/JetBrains/JetBrainsMono) | `OFL-1.1` | Bundled monospace font for chat and code blocks. |
| Fira Code | [tonsky/FiraCode](https://github.com/tonsky/FiraCode) | `OFL-1.1` | Bundled optional monospace font for chat and code blocks. |
