## Required Behavior

- Keep danger buttons red (#CC1919) with white text across themes so Material You cannot recolor them to match ordinary actions.
- Connect exclusively over HTTPS and WSS to the versioned Utaru owner API (`/api/v1/*`, `/ws/v1/*`). Never fall back to cleartext HTTP or WS, never send owner tokens in URLs or WebSocket subprotocols, and never attach owner tokens to external URLs.
- Keep the entire client native in Kotlin and Jetpack Compose with zero WebView, browser engine, terminal mode, or HTML/JavaScript execution.
- Store native device bearer tokens (`utn_`) encrypted with Android Keystore AES-GCM keys, scoped by server origin and device ID. Support automatic sliding expiry and explicit `POST /api/v1/auth/refresh` rotation.
- Never store Vault credentials, sign-in challenge codes, OAuth callbacks, or private notification credentials in Room cache or logs. Clear cached data and credentials when access ends or `401 UTR-006` revokes the device.
- Keep local file download URLs encoded per path segment while preserving `/` separators under `/api/v1/files/{root}/{path}` and `/api/v1/assets/{root}/{path}`.
- Sign dev APKs (`io.github.yrmuq.utaru.mobile.dev`) only in the dedicated signing job using `UTARU_ANDROID_DEV_KEYSTORE` and `UTARU_ANDROID_DEV_PASSWORD`, and verify the exact SHA-256 certificate digest before publishing.
- Expose full owner functionality (chat, bots, integrations, Vault, proxy, skills, plugins, policies, security journal, accounts, recovery, appearance, notifications) directly in the mobile client without requiring a separate web admin UI.
- Disable Firebase auto-initialization in the manifest and initialize the default `FirebaseApp` only when the server's notification channel is `firebase` and `FCM_CONFIG_FILE` is configured, selecting `devAppId` on `dev` builds and `appId` on release builds.
- Run `UtaruBackgroundService` and display direct WebSocket notification alerts only when the active server's notification channel is `direct` (and enabled). Disconnect live app WebSockets on `onStop()` and never open them during headless background wake-ups (such as incoming FCM messages) so Firebase mode keeps zero persistent background connections.
- Use the server preference for unused build retention. Default to disabled and apply changes only after the server accepts them.
- Treat an interrupted send as unconfirmed. Keep the original request ID, reconcile the queue and preserve the editor until the outcome is known to avoid running a prompt twice.
- Apply delayed responses only to the server and editor revision that initiated them. A new chat receiving its permanent ID must preserve unsent text, skills and attachments.
- Preserve the exact scheduled instant and explicitly send empty attachment lists when editing a timer so removed files cannot be sent.
- Stop the Direct connection and all reconnect attempts when Android reports its background time limit. Do not start a push fallback without the owner's channel selection.
- Preserve bytes of untouched package files and keep local edits available on save conflicts.
