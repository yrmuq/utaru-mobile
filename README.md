# Utaru Mobile

Native Android client for Utaru built with Kotlin and Jetpack Compose. Connects directly to the Utaru v1 owner API over HTTPS and WSS without WebView, browser engines, or terminal emulation.

## Features

- Multi-server connection manager with Android Keystore AES-GCM encrypted device tokens (`utn_`), sliding expiry, explicit token refresh, TOTP 2FA, and biometric unlock.
- Full native chat workspace with streaming responses, CommonMark Markdown rendering, copyable code blocks, file/image attachments, shared skills, message queue, provider and Vault approval cards, voice input, scheduled messages, and subagents.
- Real-time synchronization over `/ws/v1/events` with Room SQLite offline history cache and local drafts.
- Complete owner administration on device: bots and tasks, GitHub Projects, integrations and Vault (GitHub, MCP, SSH, secrets), skills and plugins, project access policy and security journal, outbound proxy, accounts/CLI updates/recovery, notifications (Direct, ntfy, dynamic Firebase FCM), and appearance settings (Dark, Light, Silver, System/Auto, English/Russian).
- Android Share integration and adaptive tablet layout with optional Split View.

## Requirements

- Android 8.0 (API 26) or newer.
- A Utaru server reachable over HTTPS and WSS (proxy port `7681` with WebSocket upgrade and `Authorization` forwarding).

## Development

```sh
./gradlew :app:testDebugUnitTest
sh packaging/apk.sh
```

Development and release builds are signed in GitHub Actions with `UTARU_ANDROID_DEV_KEYSTORE` / `UTARU_ANDROID_DEV_PASSWORD` and `UTARU_ANDROID_RELEASE_KEYSTORE` / `UTARU_ANDROID_RELEASE_PASSWORD`.

## License

Licensed under [GPL-3.0](LICENSE).

| Dependency | Project | License | Purpose |
| --- | --- | --- | --- |
| Jetpack Compose / Material 3 | AndroidX | `Apache-2.0` | Native UI framework |
| Room | AndroidX | `Apache-2.0` | Local SQLite cache |
| Biometric | AndroidX | `Apache-2.0` | Device authentication |
| OkHttp | Square | `Apache-2.0` | HTTPS and WebSocket client |
| Coil | Coil | `Apache-2.0` | Image loading and gallery |
| CommonMark | commonmark-java | `BSD-2-Clause` | Native Markdown parsing |
| Firebase Messaging | Google | `Apache-2.0` | Optional FCM push delivery |
