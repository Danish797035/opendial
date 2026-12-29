# OpenDial Privacy Policy

**Effective date:** 28 December 2026
**App:** OpenDial (`com.danish.opendial`)
**Version:** 2.1.30-beta.11

OpenDial is designed to work entirely on your device. This policy explains — in plain language — what the app accesses and why.

## Summary

- OpenDial has **no `INTERNET` permission**. It cannot upload, transmit or sync anything.
- There are **no ads, analytics, crash reporters, tracking SDKs, accounts, subscriptions or backend servers**.
- Nothing is sold, shared or disclosed to anyone, because nothing leaves your device.

## What OpenDial accesses on your device

| Data | Purpose | Where it goes |
| --- | --- | --- |
| Contacts (names, phone numbers, photos, email) | Show contacts, resolve caller names, let you pick favourites / speed dial / groups / profiles and see avatars. | Read on-device only; never copied off the device. |
| Call log (number, name, date, duration, type, SIM label) | Show the Recents tab and per-contact history; move deleted entries to Recently deleted and restore them. | Read on-device only; restoring a deleted entry writes it back to your system call log. |
| Phone / Telecom state | Place calls, answer, decline, hang up, mute, hold, add call, merge, swap, send DTMF, read the voicemail number, and show the in-call screen. | Handled by Android's Telecom service on-device. |
| Incoming call number and time | Check blocked numbers, groups, time profiles and rejection rules, and resolve the matching call screen, ringtone and status. | Checked locally by OpenDial's call screening and in-call services; never stored or sent anywhere. |
| Notes you create (text, linked name/number, optional reminder time) | Store call notes in a private SQLite database inside the app's sandbox and fire reminder notifications you asked for. | Stays on-device. |
| Call status (emoji + text) per contact | Display a short local status on the call screen. | Stays on-device; never shared with the other party. |
| Favourites, speed dial, theme, call-screen backgrounds, answering style, app icon, ringtones, video ringtones, groups, profiles, blocked numbers, after-call and auto-redial settings | Remember your customization in private app storage. | Stays on-device. |
| Photos, videos or audio you pick as backgrounds or ringtones | Copy the chosen file into the app's private storage and play/show it on the in-call screen. | Stays on-device; the system picker only shares the file you select. |
| Recently deleted calls | Keep deleted call log entries in a private database so you can restore them, removed after the retention period you choose (default 30 days) or when you clear them. | Stays on-device. |
| Notification permission | Show ongoing-call, incoming-call, auto-redial cancel and note reminder notifications and wake the in-call screen. | Local notifications only. |
| Microphone / call recordings (optional) | When you tap **Record** during an active call, capture audio from the microphone with Android's MediaRecorder and save it as an `.m4a` file in OpenDial's private app-specific storage so you can play or delete it from the Recordings screen. | Stays on-device in OpenDial's private storage; never uploaded, not included in backups, and removed when you delete the recording or uninstall the app. Android blocks third-party apps from the direct cellular call audio stream, so recordings are microphone-based and the system may silence microphone capture during a cellular call on some devices. |
| Foreground service (phone calls) | While a call is active, keep the ongoing-call notification tied to OpenDial's in-call service (`phoneCall` type) so the call controls stay in the notification panel. | Local Android service and notification only; no data leaves the device. |

OpenDial does **not** access your location, camera, SMS/MMS messages, files outside those you explicitly pick, or your accounts. The microphone is used only when you tap **Record** during an active call, and those recordings stay in OpenDial's private storage until you delete them or uninstall the app.

## Permissions and roles

- **Contacts, Call log, Phone, Notifications, Call log write (Android 9 and older)** — requested at runtime; you can decline or revoke any of them in Android Settings → Apps → OpenDial → Permissions. Without Contacts or Call log the matching tabs show a prompt instead of data; without Phone OpenDial can still open the system dialer with the number filled in.
- **Default dialer role** — chosen by you in Android's prompt. It enables OpenDial's full-screen call screen, blocked-number/profile rejection and call log editing/deletion.
- **Call screening role (Android 10+)** — chosen by you in Android's prompt. It lets OpenDial reject calls from blocked numbers and from contacts covered by an active time profile's reject rule. Call details are evaluated locally and not stored.
- **Microphone (optional)** — requested at runtime only the first time you tap **Record** during an active call; you can decline or revoke it in Android Settings → Apps → OpenDial → Permissions. Without it, recording cannot start and all other features keep working.
- **Foreground service (phone calls)** — used only while a call is active so the ongoing-call notification stays in the notification panel; it stops when the call ends.
- **Reboot permission** — used only to re-arm note reminder alarms you already set after your phone restarts.

## Backups

The **Backup & restore** feature writes a JSON file to a location you explicitly choose through Android's system file picker (for example, your own cloud drive folder). Whether that location is synced anywhere is controlled entirely by you and the storage provider you selected. OpenDial itself does not upload the file. Backups may contain favourites, speed dial, notes and reminders, call statuses, groups, profiles, blocked numbers, app settings, recently deleted calls and a default background up to 4 MB — keep the file private as you would any personal data. Call recordings are not included in backups.

Android's automatic cloud backup is disabled for OpenDial (`allowBackup="false"`). OpenDial contains no third-party SDKs.

## Children's privacy

OpenDial collects no personal data from anyone, including children.

## Changes to this policy

If a future version changes anything described here, this file will be updated in the public repository and the app's permission list will remain visible in the source code (`app/src/main/AndroidManifest.xml`). The absence of the `INTERNET` permission is a core design commitment of the project.

## Contact

For questions or issues, please open an issue in the public GitHub repository: <https://github.com/Danish797035/opendial>.
