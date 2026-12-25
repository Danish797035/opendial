# OpenDial

OpenDial is a free, open-source, offline Android phone dialer built from scratch with Kotlin and Jetpack Compose. It gives you the everyday paid-dialer extras — custom image/video call backgrounds, favourites and speed dial, call notes, local backup — without ads, subscriptions, accounts or tracking.

> **Clean-room project.** OpenDial is an independent alternative. It is not affiliated with, sponsored by, or built from the code or assets of any commercial dialer. No third-party branding, logos or resources are included.

[![License: GPL v3](https://img.shields.io/badge/License-GPLv3-blue.svg)](LICENSE)
[![Platform](https://img.shields.io/badge/Android-7.0%2B%20(API%2024)-3DDC84.svg)](#)
[![Android CI](https://github.com/Danish797035/opendial/actions/workflows/android.yml/badge.svg)](https://github.com/Danish797035/opendial/actions/workflows/android.yml)

---

## Features

| Area | What OpenDial does |
| --- | --- |
| **Dial pad** | Large Material 3 keypad, long-press `0` for `+`, long-press `2`–`9` to call a speed-dial contact, live contact-name preview while typing. |
| **Recents** | Your device call log (incoming, outgoing, missed, rejected, blocked) with type icons, duration and call-back. |
| **Contacts** | Searchable device contacts with avatars, tap-to-call, star/unstar favourites. |
| **Favourites & speed dial** | One-tap favourites plus long-press speed dial on keys `2`–`9`. |
| **Notes** | Unlimited local call notes (name, number, text) stored in SQLite; call directly from a note. |
| **Default dialer / in-call UI** | Full `InCallService` implementation with full-screen incoming call UI, answer / decline / hang up, mute, speaker, hold and a live call timer. |
| **Image & video call background** | Pick a photo or a looping muted video as the background behind the in-call controls. |
| **Local backup & restore** | Export favourites, speed-dial keys, notes, theme and a small photo background to a JSON file you choose (SAF). |
| **Themes** | System / Light / Dark Material 3 theme. |

### Privacy by design

- **No `INTERNET` permission.** The app is technically unable to send your data anywhere.
- **No ads, no analytics, no tracking, no backend, no user account.**
- Contacts, call log and notes are read on-device and stay on-device.
- Android auto-backup, screenshots-in-recents safety and cleartext traffic are disabled.
- Only the minimum components are exported (the launcher activity and the system-bound `InCallService`).

---

## Screenshots

Screenshots are not included yet — they will be added after on-device testing across Android versions. Contributions welcome.

---

## Install

### From GitHub Releases

Download the latest `OpenDial-<version>.apk` from the [Releases page](https://github.com/Danish797035/opendial/releases) and sideload it. The release APK is signed with a test key so it installs directly; if you plan to distribute your own builds, sign them with your own keystore.

### Build from source

Requirements:

- JDK 17 or newer (JDK 21 recommended)
- Android SDK with platform **API 37** and build-tools 36+
- Internet access on the build machine for Gradle to download dependencies (the app itself declares no network permission)

```bash
git clone https://github.com/Danish797035/opendial.git
cd opendial
./gradlew assembleDebug      # debug APK  -> app/build/outputs/apk/debug/app-debug.apk
./gradlew assembleRelease    # release APK -> app/build/outputs/apk/release/app-release.apk
```

Create `local.properties` with `sdk.dir=/path/to/Android/Sdk` if `ANDROID_HOME` is not set.

### First run

1. Open **OpenDial** — the Keypad tab shows a “Finish setting up OpenDial” card.
2. Tap **Set** next to *Default dialer* (or go to *Settings → Set OpenDial as default dialer*). Android will ask you to allow OpenDial to act as your dialer.
3. Tap **Allow** next to *Permissions* to grant Contacts, Call log, Phone and (on Android 13+) Notifications.
4. Open **Settings** to pick a call background, change the theme or export a local backup.

On some OEM ROMs (Xiaomi/HyperOS, OPPO/ColorOS, vivo, One UI) you may also need to allow **auto-start** or disable **battery optimisation** for OpenDial so incoming calls wake the in-call screen reliably.

---

## Tech stack

- **Language:** Kotlin 2.4.21
- **UI:** Jetpack Compose (BOM 2026.09.00) + Material 3
- **Build:** Android Gradle Plugin 9.5.1, Gradle 9.9.0 (wrapper included)
- **SDK:** compileSdk/targetSdk 37, minSdk 24 (Android 7.0+)
- **Storage:** `SQLiteOpenHelper` (notes), `SharedPreferences` (favourites, speed dial, theme, background), app-private files (background media). No Room, Hilt, or other heavy dependencies — the entire UI is Compose with hand-written vector icons.
- **Architecture:** single-activity Compose app + `InCallService`; repositories are plain objects; the dialer screen uses one `AndroidViewModel` with Compose state.

### Project layout

```
app/src/main/java/com/danish/opendial/
├── MainActivity.kt            # Compose host, tab scaffolding, dial intents, permissions
├── InCallActivity.kt          # Full-screen in-call activity (showWhenLocked)
├── DialerViewModel.kt         # UI state + actions for the main app
├── call/
│   ├── OpenDialInCallService.kt # Telecom InCallService (calls, ringing, notifications)
│   ├── InCallManager.kt       # Observable bridge between Call objects and Compose
│   ├── CallNotifications.kt   # Ongoing / incoming-call notification
│   └── CallActionReceiver.kt  # Notification action handler
├── data/
│   ├── Models.kt, PrefsStore.kt, ContactsRepository.kt, CallLogRepository.kt
│   ├── NotesRepository.kt     # SQLite notes
│   ├── BackgroundManager.kt   # Copies picked image/video into private storage
│   └── BackupManager.kt       # SAF JSON export / validated import
├── ui/
│   ├── KeypadScreen.kt, RecentsScreen.kt, ContactsScreen.kt
│   ├── FavouritesScreen.kt, NotesScreen.kt, SettingsScreen.kt
│   ├── InCallScreen.kt, components/, theme/
└── util/
    ├── PhoneUtils.kt          # Calling, formatting, number normalisation
    └── SystemState.kt         # Permissions + default-dialer helpers
```

---

## Permissions

| Permission | Why it is needed |
| --- | --- |
| `READ_CONTACTS` | Show contact names, numbers and photos; resolve caller names. |
| `READ_CALL_LOG` | Show the Recents tab. |
| `CALL_PHONE` | Place calls directly from the dial pad / Recents / Contacts / Favourites. Without it, OpenDial falls back to the system dialer. |
| `ANSWER_PHONE_CALLS` | Answer calls from the in-call UI and notification. |
| `POST_NOTIFICATIONS` | Ongoing-call and incoming-call notification (required on Android 13+). |
| `USE_FULL_SCREEN_INTENT` | Wake the in-call screen for incoming calls while locked. |
| `VIBRATE` | Vibrate while ringing. |

OpenDial **never** requests `INTERNET`, `ACCESS_FINE_LOCATION`, `READ_SMS`, `CAMERA`, `RECORD_AUDIO` or account permissions.

---

## Backup format

Exports are plain UTF-8 JSON written wherever you choose via the system file picker:

```json
{
  "app": "OpenDial",
  "schema": 1,
  "exportedAt": 1766000000000,
  "themeMode": "system",
  "favourites": [{ "contactId": 12, "name": "Asha", "number": "+91 98765 43210" }],
  "speedDial": { "2": "+91 98765 43210" },
  "notes": [{ "number": "+91 98765 43210", "name": "Asha", "text": "Call about order", "createdAt": 1766000000000 }],
  "background": { "type": "image", "imageBase64": "…" }
}
```

- Restoring **validates the whole file first**, then replaces favourites, speed-dial keys, notes, theme and photo background. Anything invalid aborts the import without touching your data.
- Only image backgrounds up to 4 MB are embedded (`imageBase64`). Video backgrounds and larger photos are not exported.
- The importer rejects files that are not OpenDial backups or use an unknown schema version.

---

## Known limitations (v1.0.0)

- In-call DTMF keypad is not shown yet (mute, speaker, hold, end and call notes are supported).
- No call recording, call blocking, SIP/VoIP accounts, video calling or dual-SIM SIM-picker UI (the system default SIM is used).
- Video backgrounds are not included in backups; only photos ≤ 4 MB are.
- UI strings are English-only for now; no localization files yet.
- Ringer behaviour follows the system ringtone and may differ on aggressive OEM battery managers.
- Automated unit/UI tests are not included yet; verification so far is a successful debug + release build, manifest lint and APK signature/permission inspection. On-device call-flow testing across OEM ROMs is ongoing — bug reports with device/Android version are very welcome.

---

## Roadmap

- [ ] In-call dial pad (DTMF) and multi-call swap/merge UI
- [ ] Dual-SIM selection dialog
- [ ] Per-contact custom backgrounds
- [ ] Localization (starting with Hindi)
- [ ] Instrumented and unit tests
- [ ] Screenshots and F-Droid-ready reproducible release instructions

---

## Contributing

Issues and pull requests are welcome — see [CONTRIBUTING.md](CONTRIBUTING.md). Please keep OpenDial 100 % offline: PRs that add `INTERNET`, ads, analytics or tracking SDKs will not be accepted.

## Privacy

See [PRIVACY.md](PRIVACY.md).

## License

OpenDial is free software: you can redistribute it and/or modify it under the terms of the **GNU General Public License v3.0** as published by the Free Software Foundation. See [LICENSE](LICENSE) for the full text.

OpenDial is distributed in the hope that it will be useful, but **WITHOUT ANY WARRANTY**; without even the implied warranty of MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.
