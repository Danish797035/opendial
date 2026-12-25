# OpenDial Privacy Policy

**Effective date:** 25 December 2026
**App:** OpenDial (`com.danish.opendial`)

OpenDial is designed to work entirely on your device. This policy explains — in plain language — what the app accesses and why.

## Summary

- OpenDial has **no `INTERNET` permission**. It cannot upload, transmit or sync anything.
- There are **no ads, analytics, crash reporters, tracking SDKs, accounts or backend servers**.
- Nothing is sold, shared or disclosed to anyone, because nothing leaves your device.

## What OpenDial accesses on your device

| Data | Purpose | Where it goes |
| --- | --- | --- |
| Contacts (names, phone numbers, photos) | Show contacts, resolve caller names, let you pick favourites / speed dial and see avatars. | Read on-device only; never copied off the device. |
| Call log (number, name, date, duration, type) | Show the Recents tab. | Read on-device only; never copied off the device. |
| Phone / Telecom state | Place calls, answer, decline, hang up, mute, hold and switch speaker, and show the in-call screen. | Handled by Android's Telecom service on-device. |
| Notes you create | Store call notes in a private SQLite database inside the app's sandbox. | Stays on-device. |
| Favourites, speed dial, theme, background choice | Remember your preferences in private app storage. | Stays on-device. |
| Photo or video you pick as a call background | Copy the chosen file into the app's private storage and display it behind the in-call controls. | Stays on-device. |
| Notification permission | Show the ongoing-call / incoming-call notification and wake the in-call screen. | Local notifications only. |

OpenDial does **not** access your location, microphone recordings, camera, SMS/MMS messages, files outside those you explicitly pick, or your accounts.

## Backups

The **Export backup** feature writes a JSON file to a location you explicitly choose through Android's system file picker (for example, your own cloud drive folder). Whether that location is synced anywhere is controlled entirely by you and the storage provider you selected. OpenDial itself does not upload the file.

Android's automatic cloud backup is disabled for OpenDial (`allowBackup="false"`).

## Permissions you can decline

All permissions are optional in the sense that you can revoke them at any time in Android Settings → Apps → OpenDial → Permissions. If you decline Contacts or Call log, the corresponding tabs show a prompt instead of data. If you decline Phone, OpenDial can still open the system dialer with the number filled in.

## Children's privacy

OpenDial collects no personal data from anyone, including children.

## Changes to this policy

If a future version changes anything described here, this file will be updated in the public repository and the app's permission list will remain visible in the source code (`app/src/main/AndroidManifest.xml`). The absence of the `INTERNET` permission is a core design commitment of the project.

## Contact

For questions or issues, please open an issue in the public GitHub repository: <https://github.com/Danish797035/opendial>.
