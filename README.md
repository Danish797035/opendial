# OpenDial

OpenDial is a free, open-source, fully offline Android dialer built from scratch with Kotlin and Jetpack Compose. **v2.0.x was a complete rebuild** that mirrors the full layout, flow and feature set of a modern paid call-customization dialer (Recents-first bottom navigation, search-first header, customization drawer) — with every feature **free and unlocked**. **v2.1.30-beta.4** is the fourth beta pre-release on the separate `beta` branch (stable **v2.1.29** remains on `main`): it polishes the OpenDial liquid-glass incoming-call notification card so the collapsed and expanded layouts look richer and fill the card — halo-ringed blue gradient avatar, green status dot + "Incoming call" line (with SIM label when Telecom reports one), an "INCOMING CALL" overline, concentric ring-pulse artwork in the expanded card, brighter glossy gradients on the avatar/buttons and red **Decline** / green **Answer** pills — with no other app changes. It keeps beta.3's replacement of the stock system ringing card and beta.2's fix where tapping any Answering style resets an explicit Call pick gesture override to Match answering style so the chosen style's pickup layout shows in the live preview and on incoming calls. Since **v2.1.30-beta.1** it adds the **Liquid Glass** and **Slider** answering styles plus the reference-image pickup layouts (grey Slider track, dark-ring Glow light with white answer button, Glide "slide to answer" bar, minimal white Swipe up / Simple you knob, and the Banner pill with Message / Urgent? chips) with matching animated live previews, an upgraded incoming caller card (photo hero with pulsing ripple ring, name/number/SIM/status pills in one glass card), in-call polish (pulsing animated timer, haptic + liquid-glass press ripples, swipe-down close for the More row), an optional **call-ended summary** (off by default) and a "Silenced · flipped face down" feedback pill. **v2.1.29** upgrades all incoming-call pickup controls — real call screen and settings preview — with a liquid-glass look (layered translucent gradients and glossy rim borders), animated Material press feedback on every answer/decline/glass button (bouncy scale + colour tint), a bobbing glowing gesture knob, swipe-direction hint emphasis, pulsing Glow light and breathing Aura halos. **v2.1.28** makes the incoming-call live preview in Personalize, Answering style and Call pick gesture actually animated — the answer knob repeats the selected swipe direction, the caller ring pulses, and the Glow light / Aura answer buttons pulse with the same animation timings as the real incoming call screen. **v2.1.27** restyles the per-number **History** call list with the same Recents day pills and cards (gradient avatar, caller name, coloured call type, time, green arrow, circular call button), places each call's recording directly under its matching call card, and removes the top-left minimize button from the call page. **v2.1.26** turns the Recents quick-action bar into **Profile · Message · History** — the duplicate quick call buttons are removed (the card's circular call button and swipe-right still call) and **History** opens that number's **Call history and Recordings** together with in-place play/stop and delete. **v2.1.25** keeps the ongoing-call notification in the notification panel as an Android 12+ `CallStyle` card anchored to a `phoneCall` foreground service (no full-screen intent or floating heads-up overlay), sorts Contacts **A–Z** with numbers and other non-letter names in a final **#** section, and adds best-effort call recording (**More → Record / Stop**, red recording timer, local `.m4a` files, **Recordings** screen in the drawer). **v2.1.24** brought the same card design to the **Contacts** tab: navy A–Z pill section headers and dark rounded contact cards with gradient avatars, bold name + number subtitle and the circular call button on the right (tap the card to open the contact). **v2.1.23** restyles the Recents list to match the reference card layout: navy **Today** pill day headers and dark rounded call cards with large gradient avatars, bold caller name + coloured **Outgoing call / Incoming call** subtitle, time with the green arrow, and a circular call button on the right — while keeping the v2.1.22 gestures (tap avatar/Profile → in-app profile, swipe right to call, swipe left to delete, tap row for quick actions). **v2.1.22** polishes Recents gestures: tap any call's avatar or the Profile quick action to open the in-app profile (for saved and unsaved numbers alike), swipe right to call and swipe left to delete to Recently deleted, and the clock quick-action button places a call. **v2.1.21** gives the ongoing-call notification the native Android 12+ call-style card — caller header with avatar, call duration and three wide horizontal pill buttons in a row: **Speaker · Mute · Hang up** (light pills for Speaker/Mute, red pill for Hang up, exactly like the system call card). It uses `NotificationCompat.CallStyle.forOngoingCall` (v2.1.25 now anchors it to a `phoneCall` foreground service without a full-screen intent so the card stays in the notification panel) and falls back safely to v2.1.20's custom RemoteViews pill layout if the platform ever rejects `CallStyle`, so it cannot crash a call. v2.1.20 fixed the ongoing-call notification that disappeared from the notification panel in v2.1.19 (non-`RemoteViews` `<Space>` spacers were removed). v2.1.18 closes the call page automatically as soon as a call ends — no lingering **Call ended** summary screen. v2.1.17 fixed the crash that redirected outgoing calls to Google Dialer: Android 12+ rejects a `CallStyle` notification with `IllegalArgumentException` unless it belongs to a foreground service or carries a full-screen intent — so every CallStyle notification (ringing and ongoing) now carries the full-screen call intent and `show()` retries with a plain fallback if the platform still rejects it. Also keeps v2.1.16's direct Telecom `placeCall` outgoing-call flow with the immediate Calling… call page, v2.1.15's **bottom More controls** (Mute · Keypad · Speaker · More), and everything from v2.1.14's phone-first compact Material 3 dial pad (keys down to 28 dp, Mini–XL presets, shape/style/corner on both Dock and Classic), v2.1.13's popup over Home (tap outside to close, fixed position), v2.1.12's transparent backdrop, live previews everywhere and top-edge resize, v2.1.11's Dock dial pad, Settings search and Pixel font, v2.1.10's JVM unit tests and CI test job, v2.1.6's blue-white app refresh and v2.1.4–v2.1.5's redesigned call screen and fully customizable pad.

No subscriptions, no coins, no reward ads, no sign-up, no cloud, no tracking — and **no `INTERNET` permission** at all.

> **Independent open-source project.** OpenDial is not affiliated with, sponsored by, or built from the code or branding of Jolt Dialer or any other commercial dialer. It contains no third-party names, logos, sounds, wallpapers, strings or proprietary assets from any commercial dialer. The app code, layouts and artwork are original and licensed under GPL-3.0. The interface uses open-source [Material Symbols](https://fonts.google.com/icons) icons (Apache-2.0), the [Inter](https://github.com/rsms/inter) font (SIL OFL 1.1) and the [Silkscreen](https://fonts.google.com/specimen/Silkscreen) pixel font (SIL OFL 1.1); see [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md).

[![License: GPL v3](https://img.shields.io/badge/License-GPLv3-blue.svg)](LICENSE)
[![Platform](https://img.shields.io/badge/Android-7.0%2B%20(API%2024)-3DDC84.svg)](#)
[![Android CI](https://github.com/Danish797035/opendial/actions/workflows/android.yml/badge.svg)](https://github.com/Danish797035/opendial/actions/workflows/android.yml)

---

## What's new

### v2.1.30-beta.4 (Beta polish · Richer incoming-call notification card — nothing else changed)

> **Beta pre-release on the `beta` branch.** `main` stays at the stable **v2.1.29** release. Same package (`com.danish.opendial`) and debug signing key as stable, so installing replaces stable; roll back with the v2.1.29 APK (or `/sdcard/Download/OpenDial-2.1.29.apk`). Still no ads, no tracking, no backend and **no `INTERNET` permission**.

- **Only the ringing notification card changed.** Everything else in the app (dialer, Recents, Contacts, Notes, Answering styles, previews, call screen, ongoing-call notification, settings) is exactly as in v2.1.30-beta.3. Same package, same actions, same full-screen intent.
- **Collapsed card feels fuller** — 3-ring halo avatar (outer sky-blue ring, inner ring, glossy blue gradient disc with the caller initial), larger caller name (15sp bold) with a **green ring dot + "Incoming call"** line (adds the SIM/account label when Telecom reports it, e.g. "Incoming call · Airtel 4G"), and bigger 40dp glossy circular **Decline / Answer** buttons with a subtle top highlight and white border. Card height stays within the 64dp collapsed limit (58dp).
- **Expanded card is now a rich call header + action bar** — instead of a plain name row with empty space, the expanded card shows a 54dp halo avatar, a sky-blue letter-spaced **INCOMING CALL** overline, a 19sp bold caller name, the green-dot "Incoming call · SIM" subtitle, and **concentric ring-pulse artwork** on the right (4 rings fading outward, like a ringing pulse). Below, full-width 48dp glossy **Decline** (red) and **Answer** (green) pills with 20dp icons and 15sp bold labels.
- **Richer glass background & buttons** — `notif_call_glass_bg` now uses a 3-stop navy gradient with a brighter blue border plus an inner white sheen line; new `notif_call_avatar_ring_bg` (halo + gradient disc), `notif_call_dot_green`, `notif_call_wave_art` (ring-pulse art); glossy 3-stop gradients and light borders on the circle and pill buttons.
- **SIM subtitle helper** — new `CallNotificationCopy.ringingSubtitle(simLabel)` returns "Incoming call" or "Incoming call · <label>" (trims blanks, falls back when unavailable). `CallNotificationCopyTest` adds `ringingSubtitleAppendsSimLabelOnlyWhenPresent`. Now **86 tests in 11 files**.
- **RemoteViews-safe** — still only `LinearLayout`, `FrameLayout`, `TextView` and `ImageView` in the notification layouts; RemoteViews-allowed-widget test covers all four call notification layouts.

### v2.1.30-beta.3 (Beta · OpenDial liquid-glass incoming-call notification card)

> **Beta pre-release on the `beta` branch.** `main` stays at the stable **v2.1.29** release. Same package (`com.danish.opendial`) and debug signing key as stable, so installing replaces stable; roll back with the v2.1.29 APK (or `/sdcard/Download/OpenDial-2.1.29.apk`). Still no ads, no tracking, no backend and **no `INTERNET` permission**.

- **Own liquid-glass ringing notification** — incoming calls no longer show the stock Android `CallStyle` card (which repeated the caller name on the second line and looked different from OpenDial). The notification panel now shows OpenDial's own dark liquid-glass card: gradient avatar with the caller initial, caller name, a single **"Incoming call"** line, and red **Decline** / green **Answer** pills side by side. In the compact/collapsed view it shows the avatar, name + "Incoming call" and two circular red/green call buttons; expanding the notification shows the full pill buttons.
- **Same actions, same call flow** — Decline and Answer send the same `CallActionReceiver` broadcasts, tapping the card opens the call screen, and the ringing notification keeps the call-screen full-screen intent (wakes the call page while locked) on the high-importance call channel. Ongoing calls keep the native Android 12+ `CallStyle` panel card from v2.1.25 unchanged.
- **RemoteViews-safe layouts** — only SystemUI-allowed widgets (`LinearLayout`, `FrameLayout`, `TextView`, `ImageView`) are used, so the custom card inflates reliably on Android 7–11 and Android 12+ alike. New drawables give the card its navy glass gradient, blue gradient avatar and glossy red/green pills.
- **Tests** — `CallNotificationCopyTest` extended with `callerInitial` (contact name, phone number, blank/unknown) and the RemoteViews-allowed-widget check now covers all four notification layouts (ringing compact + expanded, ongoing compact + expanded). Now **85 tests in 11 files**.
- **Everything from beta.2 / beta.1 stays** — reference-image pickup layouts, Answering style resetting an explicit Call pick gesture override, Liquid Glass + Slider styles, caller card, in-call polish, optional call-ended summary (default OFF) and silenced pill.

### v2.1.30-beta.2 (Beta fix · Selecting an Answering style now updates the pickup layout + live preview)

> **Beta pre-release on the `beta` branch.** `main` stays at the stable **v2.1.29** release. Same package (`com.danish.opendial`) and debug signing key as stable, so installing replaces stable; roll back with the v2.1.29 APK (or `/sdcard/Download/OpenDial-2.1.29.apk`). Still no ads, no tracking, no backend and **no `INTERNET` permission**.

- **Fix — the live preview didn't change when picking Answering styles.** If **Call pick gesture** was set to an explicit override such as **Swipe right**, the preview (and the incoming-call screen) kept showing that swipe panel for every style, so **Banner**, **Liquid Glass**, **Slider**, **Glow light**, **Glide**, **Swipe up / Simple you**, **Google**, **Material**, **Compact** and the rest looked identical.
- **Tapping a style now applies its layout** — picking any **Answering style** (card or radio button) also resets **Call pick gesture** to **Match answering style**, so the chosen style's pickup controls show immediately in the **Answering style / Personalize** live preview and on incoming calls. You can still deliberately re-apply an explicit gesture (Tap buttons / Swipe up / Swipe right / Any direction / Slide up + Decline button) afterwards from the **Call pick gesture** screen.
- **Override notice** — while an explicit gesture is overriding the style layout, the Answering style screen shows a clear note and the Call pick gesture row explains it ("overrides style layouts — tap a style to match it"); the Call pick gesture screen text also mentions that tapping a style switches back to Match answering style.
- **Preview + layout coverage** — with Match answering style, selecting each reference-image layout now switches the live preview and incoming-call controls: grey **Slider** track with red ↔ green knob, dark-ring **Glow light** with white answer button + red Decline pill, **Glide** slide-to-answer bar with white knob and Decline action, minimal white **Swipe up / Simple you** knob with italic hints and Message chip, and **Banner** with Message / Urgent? chips above the Decline · answer · Answer pill; **Liquid Glass**, **Aura**, **Compact**, **Fullscreen / Google**, **Material**, **Classic** and **Two button** also update as before.
- **Tests** — new `AnswerGestureResolveTest.stylePickResetsOverrideSoStyleLayoutShows` case locks that after a style pick every reference-image style resolves to its own pickup layout. Now **84 tests in 11 files**.
- **Everything from v2.1.30-beta.1 stays** — reference-image pickup layouts, Liquid Glass + Slider styles, upgraded caller card, in-call polish, optional call-ended summary (default OFF), silenced pill, and stable `main` / v2.1.29 remain untouched.

### v2.1.30-beta.1 (Beta · Call experience: reference-image pickup layouts, Liquid Glass & Slider styles, caller card, in-call polish, optional call-ended summary, silenced pill)

> **Beta pre-release on the `beta` branch.** `main` stays at the stable **v2.1.29** release. This beta uses the same package (`com.danish.opendial`) and the same debug signing key, so installing it **replaces** a stable install on the phone; to roll back, install the stable APK from the v2.1.29 release (or `/sdcard/Download/OpenDial-2.1.29.apk`). Still no ads, no tracking, no backend and **no `INTERNET` permission**.

- **Reference-image call pickup layouts (real call screen + live previews)** — the pickup controls in **Answering style / Call pick gesture / Personalize** live previews mirror the real incoming-call controls layout-for-layout and timing-for-timing:
  - **Slider (new style)** — a grey glass track pill with **Decline** on the left and **Answer** on the right; the centre knob starts neutral, turns red with the decline icon when dragged left and green with the phone icon when dragged right. Crossing the threshold flies the knob to that end and answers/declines; releasing early snaps back to the centre. Label: "Slide right to answer · left to decline".
  - **Glow light** — dark concentric pulsing rings around a white circular phone **Answer** button (green phone icon), with a red glass **Decline** pill below. The live preview repeats the ring pulse and halo.
  - **Glide** — a glassy "slide to answer" pill with a white circular knob holding the green phone icon; drag the knob right to answer (the text fades as the knob crosses the threshold and the knob flies to the end). A small **Decline** action sits below the bar. Label: "Slide right to answer".
  - **Swipe up / Simple you** — a white minimal layout: a white circular knob with the green phone icon, italic **"↑ Swipe up to answer"** / **"↓ Swipe down to decline"** hints and the **Message** pill above; drag up to answer, down to decline. Explicit swipe gestures still override the style layout.
  - **Banner** — **Message** and **Urgent?** glass chips above a bottom glass pill with **Decline** on the left, a larger green **Answer** circle in the centre and **Answer** on the right. Message opens the quick-reply list; Urgent? sends the "Urgent? Please call me back." reply and declines the call. The generic Speaker/Message/Remind me row is hidden for Banner only so the reference layout fits without duplicate chips.
  - All five layouts are capped to phone width, use proportional/weighted controls and centred spacing so they stay inside the screen on narrow 360 dp phones and in the live preview cards without sideways overflow.
- **Liquid Glass (new style, 14 styles total)** — two large shimmering glass **Decline / Answer** pills with a moving highlight, glow and bouncy press scale, sized by weight so they fit narrow screens. Both new styles appear in **Answering style** and in the animated **Answering style / Personalize / Call pick gesture** live previews; explicit Call pick gestures (Tap buttons / Swipe…) still override the style layout.
- **Upgraded incoming caller card** — while ringing, the caller photo/avatar hero gains an extra pulsing ripple ring, and the name, number pill, best-effort SIM/account label (from Telecom `PhoneAccount`, shown only when the device provides it) and the contact's status emoji + text are grouped inside one liquid-glass card. Ongoing calls keep the existing layout.
- **In-call polish** — the live timer now pulses with a breathing green dot and softly scaling digits (`Ongoing call · mm:ss`); Mute · Keypad · Speaker · More glass pills, the Hold / Add call / Note / Record / Swap / Merge compact glass buttons and the red End-call pill animate on press with a springy scale, a glass rim flash, an expanding liquid-glass ripple and a light haptic tick (Answer/Decline, Banner and small glass buttons tick too; Gesture answer and Slider tick when you cross the answer/decline threshold). The expanded **More** row now shows a small drag handle and can be **swiped down to close**.
- **Optional call-ended summary (default OFF)** — new **After Call Options → Call-ended summary** switch. When off (default), the call page still closes immediately when a call ends, exactly like v2.1.18+. When on, ending a call shows a small glass card with caller name/number, duration (or "Not connected"), recording status ("Recording saved" / "Call not recorded") and actions **Call back · Add note · Done**, plus **Save number** for unsaved numbers. Back or Done returns to Home. Stored locally as `callEndedSummary` (normalised, serialised, parsed; older backups load with it off).
- **Silenced feedback pill** — when Flip to silence silences a ringing call, a small liquid-glass pill "Silenced · flipped face down" appears on the call screen so it is clear the ringer was silenced (the call is not rejected).
- **Everything from stable is unchanged** — Recents / Contacts / History / Notes cards, notification panel CallStyle, recording, dial pad, backups, permissions and **no `INTERNET` permission**; stable `main` and releases v2.1.29 and older are untouched.
- **Verification** — **83 tests in 11 files** (new `AnswerGestureResolveTest` case for the beta styles, Glide resolution/label and Slider label plus `CustomizationStoreTest` case for new styles + `callEndedSummary` default/round-trip; existing round-trip and key-list tests now cover `callEndedSummary`), repository guards 15/15, debug + release builds, APK version / permissions / signature / SHA-256 verified. Real-device checking of the new/updated pickup layouts (Slider, Glide, Glow light, Swipe up / Simple you, Banner), their live previews, caller card, press ripples/haptics, swipe-down More row, silenced pill and the optional call-ended summary after installing the APK is still needed on your phone.

### v2.1.29 (Liquid-glass call pickup controls · animated Material buttons · richer swipe gesture & preview animation)

- **Liquid-glass pickup controls** — the incoming-call gesture panel, the top Speaker · Message · Remind me glass buttons, the Banner bar and every answer/decline button now use a layered liquid-glass surface: translucent top-lit gradients, a glossy white rim that fades through the middle, soft coloured shadows and a top gloss highlight. The settings live previews use the same liquid-glass treatment at miniature size.
- **Animated Material colour buttons** — all Answer / Decline buttons (Two button, Classic, Material, Compact, Fullscreen, Google, Glow light, Aura, Banner) and the small glass buttons now animate on press: bouncy spring scale-down (0.92× / 0.93×), animated accent colour tint (pressed colour is blended 20 % toward white) and elevated shadow that settles while pressed. Banner buttons animate their container tint and scale too.
- **Better swipe gesture animation (real call screen)** — the answer knob now gently bobs in the answer direction while idle (up for Swipe up / Slide up / Any direction, right for Swipe right, left for Swipe left) with a pulsing green glow ring, the gesture panel glows green as you drag past the threshold, the knob scales up while dragging, and the matching direction hint pill brightens, gains a tinted border and scales up as you drag toward it (so you can see which direction is active).
- **Glow light & Aura enhanced** — Glow light keeps its 1100 ms expanding halo now layered under the liquid-glass button; Aura's halo pulses alpha 0.15 → 0.6 and now also breathes in size (0.94× → 1.10×, 1400 ms reversing).
- **Settings live preview matches** — the animated gesture preview now shows the same liquid-glass panel, glowing pulsing knob, glassy bordered hint pills, liquid-glass coloured buttons and breathing Aura halo as the real call screen.
- **Everything else unchanged** — Recents/Contacts/History, notification panel, recording, dial pad, settings, backups, permissions and **no `INTERNET` permission** are untouched. The real call screen's swipe thresholds, fly-out timing (130 ms) and answer/decline actions are unchanged; the preview stays an automatic demo loop.
- **Verification** — **81 tests in 11 files** (existing style/gesture resolution and preview demo-direction tests still pass), repository guards 15/15, debug + release builds, APK version / permissions / signature / SHA-256 verified. Real-device checking of the new liquid-glass controls and animations after installing the APK is still needed on your phone.

### v2.1.28 (Animated incoming-call live preview: swipe gesture demo, glow/aura pulses, pulsing caller ring)

- **Call pick gesture preview is now animated** — in **Personalize**, **Answering style** and **Call pick gesture**, the live preview shows the real gesture control layout (hint pills at the edges, green answer knob in the centre, plus the red Decline button for **Slide up + Decline button**) and loops the knob along the chosen swipe direction: up for Swipe up / Slide up, right for Swipe right, left for Swipe left, and all four directions for Any direction (up/right answer, down/left decline).
- **Same animations as the real incoming call screen** — the caller avatar ring pulses like the ringing call screen, **Glow light** pulses its green halo outward (scale 1 → 1.45, alpha 0.55 → 0, 1100 ms repeating) and **Aura** pulses its coloured halo (alpha 0.15 → 0.6, 1400 ms reversing), using the same timings and colours as `InCallScreen`. Button-style previews still react instantly when you switch answering style or gesture.
- **Preview only** — the real incoming call screen, Recents/Contacts/History, notification panel, recording, dial pad, settings, permissions and **no `INTERNET` permission** are unchanged. The preview is an automatic demo loop (not draggable/tappable), so the real call screen's drag gesture is untouched.
- **Verification** — **81 tests in 11 files** (new `AnswerGestureResolveTest` case locks `demoDirections()` for every gesture and button layouts), repository guards 15/15, debug + release builds, APK version / permissions / signature / SHA-256 verified. Real-device checking of the animated previews after installing the APK is still needed on your phone.

### v2.1.27 (History call list matches Recents cards · recording under its call · call-page minimize button removed)

- **History call list looks like Recents** — the per-number **History** screen now groups calls under the same navy day pills (**Today**, **Yesterday**, **26 Dec**, …) and shows each call in the same dark rounded card (or white card in light themes) as Recents: 44 dp gradient avatar, bold caller name/number, coloured call-type icon and subtitle (**Outgoing call** / **Incoming call** / **Missed call** / …), time, green arrow and the circular call button on the right. Tapping the call button still places the call. Recents and Contacts cards are untouched.
- **Recording placed directly under its call** — each saved recording whose save time falls inside the call's time window (call start → start + duration, with a 2-minute tolerance) is shown right beneath that call's card in History, using the existing recording row (title, date, size, play/stop, delete). If several recordings belong to the same call they stack in order; if a recording's call is not in the call log (or was deleted) it stays under **Recordings** at the bottom, and if there are no calls yet the existing empty notes are shown.
- **Call page minimize button removed** — the top-left glass chevron button is gone from the call page (calling, ringing and Calling… states alike). Everything else on the call page, including **Mute · Keypad · Speaker · More**, **End call**, the recording pill and the ongoing notification card, is unchanged. Leaving the call page with the system Home/Recents button still keeps the call running through `InCallService` and its notification.
- **Everything else stays** — Recents quick actions (Profile · Message · History), Contacts A–Z + `#` order, per-number recording matching by number/contact name, recording controls, notification panel card, permissions and **no `INTERNET` permission** are unchanged.
- **Verification** — **80 tests in 11 files** (3 new `RecordingNamingTest` cases lock recording → call time-window assignment, unmatched recordings and nearest-call selection), repository guards 15/15, debug + release builds, APK version / permissions / signature / SHA-256 verified. Real-device testing of the restyled History list, inline recordings and the call page after installing the APK is still needed on your phone.

### v2.1.26 (Recents quick actions: Profile · Message · History · per-number history shows calls + recordings)

- **Recents quick-action bar simplified** — tap a Recents card to expand the action bar and it now shows three circular buttons: **Profile** (person-plus for unsaved numbers, contact card for saved contacts), **Message**, and **History** (clock icon). The **Call now** button and the duplicate call action on the clock button are removed; calling still works from the card's circular call button on the right and from swipe-right (plus Profile → Call).
- **History opens per-number call history + recordings** — the **History** quick action opens the number's History screen. It lists every call with that number under **Call history** (type, duration, date/time, call button) and lists that number's saved recordings under **Recordings** with the same play/stop and delete controls as the Recordings drawer screen. If there are none, each section shows a short empty note.
- **How recordings are matched to a number** — recordings are stored as `call_<label>_<timestamp>.m4a`, where the label is the caller's saved contact name at recording time or the number for unsaved callers. The History screen shows recordings whose label matches the number (last 10 digits, any formatting) or the saved contact's name (punctuation/spacing-insensitive). A recording made under a different name before a contact was renamed or saved may not appear under the new name.
- **Everything else stays** — Recents and Contacts card design, Favourites, Notes, dial pad, call screen, recording controls, notification panel card, Contacts A–Z + `#` order, permissions and **no `INTERNET` permission** are unchanged.
- **Verification** — **77 tests in 11 files** (3 new `RecordingNamingTest` cases lock number matching across formats, contact-name matching and non-matches), repository guards 15/15, debug + release builds, APK version / permissions / signature / SHA-256 verified. Real-device testing of the new quick-action bar and per-number History recordings list after installing the APK is still needed on your phone.

### v2.1.25 (ongoing-call notification stays in the panel · Contacts A–Z + # last · call recording)

- **Ongoing-call notification now lands in the notification panel** — the bug was the ongoing `CallStyle` card's full-screen intent (added in v2.1.21 only to satisfy Android 12+'s "foreground service or full-screen intent" rule), which made the system show the call card as a heads-up overlay floating over the home screen instead of a normal panel notification. `OpenDialInCallService` is now declared with `android:foregroundServiceType="phoneCall"` and, while a call is ongoing, posts the call card through `startForeground()` on its own default-importance channel **Ongoing call** (`opendial_calls_ongoing`). The ongoing `CallStyle` card no longer has a full-screen intent, so Android keeps it quietly in the notification panel (still with the native **Speaker · Mute / Unmute · Hang up** pills and live chronometer on Android 12+). Ringing notifications still use `CallStyle` + full-screen intent and are unchanged.
- **Safe fallback if the foreground start is blocked** — if an OEM/Android background policy rejects `startForeground()` or the platform rejects `CallStyle`, OpenDial posts the custom RemoteViews pill card through `NotificationManagerCompat` instead (also on the same quiet channel and with no full-screen intent), so the call controls remain in the panel on every device. `FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_PHONE_CALL` and `MANAGE_OWN_CALLS` are declared for the `phoneCall` service type; nothing else in the calling flow changed.
- **Contacts A–Z with `#` last** — the Contacts tab now sorts contacts under **A, B, C … Z** pill headers, with numbers, symbols and names that do not begin with a Latin letter (including non-Latin scripts) collected in a final **#** section at the bottom. Accented Latin letters (for example `élan`) go under their base letter; names inside each section are sorted case-insensitively. The v2.1.24 card layout, avatars, call buttons and tap-to-open behaviour are untouched.
- **Call recording (best effort, on-device only)** — during an active call tap **More → Record** to start and **Stop** to finish. A red **Recording · mm:ss** pill appears on the call page while recording, and recordings stop automatically when the call ends or the in-call service is destroyed. Audio is captured with `MediaRecorder` (microphone, AAC in MPEG-4 `.m4a`) into OpenDial's app-specific `Recordings` folder (no storage permission). A new **Recordings** entry in the side drawer lists saved recordings with date and size and lets you play/stop or delete them. `RECORD_AUDIO` is requested at runtime only the first time you tap Record; it is not part of the core permission prompt.
- **Recording limitation (honest disclosure)** — Android blocks third-party apps from the cellular call audio stream (`VOICE_CALL` / `VOICE_DOWNLINK` are privileged), so OpenDial records from the microphone. Keep **Speaker** on for the best chance of capturing both sides; Android's concurrent-capture rules may silence an ordinary app's microphone during an active cellular call on some devices/ROMs, so you may hear only your own side, the remote side may be quiet, or the microphone may be refused/busy. Recording is not guaranteed to capture the remote party's voice on every phone.
- **Everything else stays** — Favourites, Notes, Recents cards/gestures, dial pad, contact/Recents card design, call screen, ringing notification, outgoing Telecom flow, settings, backups and **no `INTERNET` permission** are unchanged.
- **Verification** — **74 tests in 11 files** (new `ContactSectionsTest` locks the A–Z + `#` last ordering, accented letters and number/symbol handling; `RecordingNamingTest` locks recording file-name sanitisation and label parsing), repository guards 15/15, debug + release builds, APK version / permissions / signature / SHA-256 verified. Real-device testing of the notification panel card, Contacts order and recording capture after installing the APK is still needed on your phone.

### v2.1.24 (Contacts cards: A–Z pills · gradient avatars · circular call button)

- **Contacts tab matches Recents** — every contact now sits in the same dark rounded card as Recents (10 dp side margins, 18 dp radius, 1 dp outline, 8 dp vertical gap; white cards with the theme outline in light themes), with navy A–Z pill section headers replacing the plain letter labels.
- **Same row layout** — 44 dp gradient avatar (blue for digit initials, pink for letters; contact photo when set), bold 18 sp name, 13 sp number subtitle and the 42 dp circular dark call button (white phone icon) on the right. Tapping the card still opens the contact profile; tapping the call button places the call.
- **Shared card components** — `ListPill`, `listCardPalette()` and `ListCallButton` are shared by Recents and Contacts so both tabs stay visually identical; Recents behaviour and design are unchanged.
- **Everything else stays** — Favourites, Notes, Recents, dial pad, search, call screen, notifications, settings, permissions and **no `INTERNET` permission** are unchanged.
- **Verification** — **67 tests in 9 files** (unchanged test suite, all passing), repository guards 15/15, debug + release builds, APK version / permissions / signature / SHA-256 verified. Real-device visual testing after installing the APK is still needed on your phone.

### v2.1.23 (Recents cards: Today pill · gradient avatars · call-type subtitles · circular call button)

- **New Recents call cards** — each call now sits in a dark rounded card (10 dp side margins, 18 dp corners, subtle 1 dp outline, 8 dp vertical gap) instead of a flat row, with a navy pill day header (**Today**, **Yesterday**, …) above each group. Light themes use white cards with the theme outline instead of the dark navy fill.
- **Gradient avatars** — the 44 dp avatar uses the reference cyan → blue → indigo gradient for numbers (digit initials) and the pink → magenta gradient for named callers (letter initials), with a bold white initial; contact photos are shown when available. Only the Recents list uses `gradient = true`; avatars elsewhere are unchanged.
- **Caller info layout** — caller name/number is bold 18 sp, with a second line showing the call-type arrow + label (**Outgoing call** in blue, **Incoming call** in pink, **Missed call** in red, plus Rejected / Blocked / Voicemail / Call). On the right: the call time, the green ↗ arrow and a circular dark call button (42 dp) with the white phone icon.
- **Actions unchanged** — the circular call button places the call; tapping the row still expands the v2.1.22 quick-action bar (Call now · Profile · Message · Call); tapping the avatar or Profile opens the in-app profile; swipe right calls and swipe left deletes to **Recently deleted**; long-press multi-select delete, filters, dial-pad FAB, default-dialer banner and empty state are unchanged. No permissions, manifest, notification, call-screen or theme logic changed.
- **Verification** — **67 tests in 9 files** (new `RecentsStyleTest` locks the "Outgoing call" / "Incoming call" / "Missed call" / "Rejected call" / "Blocked call" / "Voicemail" / "Call" labels and the digit → blue / letter → pink avatar rule), repository guards 15/15, debug + release builds, APK version / permissions / signature / SHA-256 verified. Real-device visual testing after installing the APK is still needed on your phone.

### v2.1.22 (Recents gestures: tap to profile · tap clock to call · swipe left to delete)

- **Tap to profile** — tapping the round avatar on any Recents row, or the Profile quick-action button in the expanded bar (person-plus for unsaved numbers, contact card for saved contacts), now opens OpenDial's in-app profile screen for that number instead of jumping to the system "Add contact" chooser. Unsaved numbers get the same profile with Call, Message, Save, Customize call and Call history (View all) actions; saved contacts keep their existing profile.
- **Swipe left to delete** — swiping a Recents row to the left now moves that call to **Recently deleted** (restorable from Settings › Recently deleted within the retention period, confirmed with the same "moved to Recently deleted" toast) instead of opening the SMS composer. Swipe right still calls. The Settings switch is relabelled **Swipe to call or delete**; the stored preference key and backups are unchanged (`swipeToCall`).
- **Tap to call on the clock button** — the fourth circular quick-action button (clock / history icon) in the expanded action bar now places a call, as annotated in the reference screenshot. Per-number call history is still reachable from the profile screen's **Call history → View all** button (and from contact details).
- **Everything else stays** — the first (phone) button still calls, the chat button still opens the message composer, long-press multi-select delete, filters, the dial-pad FAB, all call-screen / notification / Telecom behaviour from v2.1.21 and earlier releases, permissions and **no `INTERNET` permission** are unchanged.
- **Verification** — **62 tests in 8 files** (new `RecentsSwipeTest` locks swipe right → call, swipe left → delete and short drags → nothing), repository guards 15/15, debug + release builds, APK version / permissions / signature / SHA-256 verified. Real-device testing after installing the APK is still needed on your phone.

### v2.1.21 (ongoing-call notification: native Android 12+ call card · Speaker · Mute · Hang up pills)

- **Native call-style ongoing notification on Android 12+** — the ongoing-call notification now uses `NotificationCompat.CallStyle.forOngoingCall(person, hangUpIntent)` with the **Speaker** and **Mute / Unmute** actions added as custom actions. The platform CallStyle template renders the familiar system call card: caller name and status with avatar, optional call duration chronometer (`setWhen(activeSinceMillis)` + `setUsesChronometer(true)`), and three wide horizontal pill buttons in one row — **Speaker · Mute · Hang up** — with the hang-up pill in OpenDial's red (`call_red`); tapping them still sends the same `CallActionReceiver` broadcasts (speaker toggle, mute toggle, hang up). The old v2.1.19/20 buttons were compact vertical icon-over-label pills; this release matches the system call-card layout shown in the reference screenshot.
- **CallStyle validity + safe fallback** — Android 12+ `NotificationManagerService` rejects a `CallStyle` notification unless it is tied to a foreground service or carries a full-screen intent. The ongoing CallStyle notification therefore attaches the same call-screen `fullScreenIntent` as the ringing notification (OpenDial holds `USE_FULL_SCREEN_INTENT`). If the platform still rejects `CallStyle` (for example on an Android 14+ device where the full-screen intent permission is denied), `show()` still catches the `RuntimeException` and retries once with the fixed v2.1.20 custom RemoteViews pill card (now also ordered **Speaker · Mute · Hang up** with the **Hang up** label), so the notification can never disappear or crash a call.
- **Android 7–11 unchanged fallback** — on API 24–30 (no platform CallStyle) the custom RemoteViews layout is used, with the same Speaker · Mute · Hang up order and labels.
- **Everything else stays** — automatic call-page close when a call ends (v2.1.18), outgoing Telecom `placeCall`, the call page, ringing CallStyle Answer / Decline, permissions and all other features are unchanged.
- **Verification** — **59 tests in 7 files**, repository guards 15/15, debug + release builds, APK version / permissions / signature / SHA-256 verified, still no new permissions and **no `INTERNET` permission**. Real-device visual testing after installing the APK is still needed on your phone.

### v2.1.20 (fix: ongoing-call notification disappeared from the notification panel)

- **Root cause** — v2.1.19's custom notification layouts (`notification_call_ongoing_small.xml` / `notification_call_ongoing_big.xml`) used `<Space>` elements as spacers. `android.widget.Space` is not annotated `@RemoteView`, and Android's SystemUI only inflates `RemoteViews`-allowed widgets (`LinearLayout`, `TextView`, `ImageView`, etc.), so inflating the ongoing-call notification failed and the notification (and its panel entry) disappeared during a call.
- **Fix** — removed every `<Space>` from both ongoing-notification layouts and replaced them with `layout_marginEnd` / `layout_marginTop` on the button containers. Icon tints (`android:tint` white for the buttons, green for the expanded header icon) now come from XML instead of reflection calls (`setColorFilter`), and the static expanded header icon is set with `android:src` in XML.
- **Pill buttons unchanged** — the compact **Mute / Unmute**, **Speaker** and red **End** pill buttons (icon above short label), collapsed row + expanded card layouts, and all `CallActionReceiver` click actions are the same as v2.1.19. Ringing notifications, call-page auto-close (v2.1.18) and everything else are untouched.
- **New guard test** — a JVM test parses both ongoing-notification layouts and fails if any widget outside the `RemoteViews`-allowed set is used, so `<Space>`-style inflation errors cannot come back unnoticed.
- **Verification** — **59 tests in 7 files**, repository guards 15/15, debug + release builds, APK version / permissions / signature / SHA-256 verified, still no new permissions and **no `INTERNET` permission**. Real-device visual testing after installing the APK is still needed on your phone.

### v2.1.19 (ongoing-call notification buttons: compact icon + label pills · Mute · Speaker · red End)

- **Notification panel buttons redesigned** — the ongoing-call notification now uses a custom RemoteViews layout with three compact pill buttons in one row: **Mute / Unmute** (mic icon), **Speaker** (volume icon that switches with the speaker state) and **End** (red pill with hang-up icon). Each button shows its icon above the label — the same idea as big call-app notification buttons but slightly smaller (42 dp compact / 50 dp expanded, 16–20 dp icons, 9–10 sp labels) and drawn in OpenDial's own dark slate + red colours; no third-party logos, glows or brand assets are used.
- **Collapsed + expanded views** — collapsed notifications show a compact single-row card (caller + status on the left, three small pill buttons on the right); expanding the notification shows the larger card with the caller/status header and three equal-width pill buttons. Tapping any button sends the same `CallActionReceiver` broadcasts (Mute/Unmute, Speaker toggle, End call), so labels/icons stay in sync with the call page.
- **No other changes** — ringing notifications (native Answer/Decline CallStyle on Android 12+), automatic call-page close when a call ends, outgoing Telecom `placeCall`, the call page, permissions and all other features are unchanged.
- **Verification** — **58 tests in 7 files**, repository guards 15/15, debug + release builds, APK version / permissions / signature / SHA-256 verified, still no new permissions and **no `INTERNET` permission**. Real-device visual testing after installing the APK is still needed on your phone.

### v2.1.18 (call page closes automatically when the call ends · notification Mute / Speaker / End call buttons kept)

- **No more lingering "Call ended" screen** — when a call ends (the other side hangs up, you tap End call in the call page or notification, or the call is not connected), the full-screen call page now closes immediately and you return straight to the dialer/Home. The separate after-call summary screen (Call ended · Call not connected · Call again / Add note / Done) is no longer opened; its `AfterCallActivity`, `AfterCallScreen` and `AfterCallState` holder were removed.
- **Notification panel buttons stay** — the ongoing-call notification keeps the three live buttons **Mute / Unmute · Speaker on / off · End call** as plain notification actions on every Android version. Tapping them still controls the live call through the same `InCallManager` methods and the labels update with the call state; 2 new JVM tests lock the button order, labels and icons.
- **After Call Options cleanup** — Settings › After Call Options now explains that the call screen closes automatically after a call and still offers the voicemail number shortcut; the obsolete "After-call summary" switch was removed. The saved `afterCallSummary` field is kept in backups/settings for backward compatibility.
- **Everything from v2.1.17 stays** — outgoing calls stay in OpenDial's call page (no Google Dialer redirect), the ongoing notification never uses `CallStyle`, and incoming ringing calls keep the native Answer / Decline call-style notification on Android 12+.
- **Verification** — **58 tests in 7 files**, repository guards 15/15, debug + release builds, APK version / permissions / signature / SHA-256 verified, still no new permissions and **no `INTERNET` permission**. Real-device testing after installing the APK is still needed on your phone.

### v2.1.17 (fix: ongoing-call notification crash that handed calls to Google Dialer)

- **Root cause of the Google Dialer redirect** — v2.1.15 added a native call-style notification (`NotificationCompat.CallStyle.forOngoingCall`) for outgoing and active calls. Android 12+ (`NotificationManagerService`) rejects any `CallStyle` notification that is not tied to a foreground service and carries no full-screen intent by throwing `IllegalArgumentException("… CallStyle notifications must either be for a foreground Service or use a fullScreenIntent.")` straight out of `notify()`. OpenDial's `CallNotifications.show()` only caught `SecurityException`, so the exception escaped on the main thread inside `InCallManager.publish()` → `OpenDialInCallService.onCallAdded()` / call-state callback, killed the OpenDial process during call setup, and Telecom handed the live call to the preloaded phone app (Google Dialer). Incoming calls were hit too as soon as they were answered (the ringing notification was valid because it sets a full-screen intent; the ongoing update after answering had none).
- **Ongoing notification is now a plain notification on every Android version** — the same live **Mute / Unmute**, **Speaker on / off** and **End call** shortcuts are added as regular notification actions (the Android 7–11 code path, now used everywhere). No new permission, foreground service or full-screen intent is added, and the shortcuts still call the same `InCallManager` methods and stay in sync with the call page.
- **Incoming ringing keeps native CallStyle** — the Android 12+ Answer / Decline call-style layout is unchanged because the ringing notification sets a full-screen intent. If the platform ever rejects it (for example a revoked full-screen intent permission), `show()` now retries once as a plain Answer / Decline notification; all notification failures are caught so a notification can never crash an active call.
- **Everything from v2.1.16 stays** — outgoing calls as the default Phone app are still placed directly through `TelecomManager.placeCall`, the full-screen call page opens immediately with the Calling… placeholder, the bottom row is Mute · Keypad · Speaker · More with extras expanding above, and the incoming/outgoing call pages are unchanged.
- **Verification** — 2 new JVM tests lock the notification style rule (ongoing calls never use `CallStyle` on any API level; ringing calls use `CallStyle` on Android 12+ only) — **56 tests in 7 files**, repository guards 15/15, debug + release builds, APK version / permissions / signature / SHA-256 verified, still no new permissions and **no `INTERNET` permission**. Real-device call testing after installing the APK is still needed on your phone.

### v2.1.16 (outgoing calls placed through Telecom — call page opens and the call connects)

- **Fixed v2.1.15 regression where the call did not go out** — tapping Call showed the Calling… call page, but the phone call was never placed (it closed after 8 seconds). The default Phone app should place calls with `TelecomManager.placeCall(Uri, Bundle)`, Android's documented API for the `ROLE_DIALER` holder, instead of `Intent.ACTION_CALL`; OpenDial now does exactly that when it holds the default Phone role and has `CALL_PHONE`. The call is sent straight to Telecom (the same path already used by Add call and auto redial), and the full-screen call page opens immediately from the foreground with the Calling… placeholder, then switches to live call controls as soon as `InCallService` reports the call.
- **Safe fallbacks kept** — without the default Phone role OpenDial still uses `ACTION_CALL` (or `ACTION_DIAL` when `CALL_PHONE` is missing), and if `placeCall` throws it falls back to `ACTION_CALL`. The 8-second placeholder safety net now also shows a short "Could not place call. Check SIM or network." message if Telecom never reports a call.
- **Everything from v2.1.15 stays** — More sits at the bottom of the call page (Mute · Keypad · Speaker · More, with Hold / Add call / Note / Swap / Merge expanding above it), and the ongoing-call notification has live **End call**, **Mute / Unmute** and **Speaker on / Speaker off** shortcuts (native call-style on Android 12+).
- **Verification** — 3 new JVM tests cover the outgoing-call route decision (default dialer + `CALL_PHONE` → Telecom `placeCall`; non-default dialer → `ACTION_CALL`; missing permission → `ACTION_DIAL`) — **54 tests in 7 files**, repository guards 15/15, debug + release builds, APK permissions/signature verified, still no new permissions and **no `INTERNET` permission**.

### v2.1.15 (call page opens on outgoing calls, bottom More controls & notification call shortcuts)

- **Outgoing calls open the call page immediately** — dialling a number from the dial pad, Recents, Contacts or Favourites now opens the full-screen call page right away instead of landing on the notification. OpenDial starts the call page from the foreground UI with a lightweight **Calling…** placeholder (contact photo/name when available, number chip, animated calling state, End button, top-left minimize) while Telecom binds the call, then seamlessly switches to the live call controls. If the network rejects the call before Telecom reports it, the placeholder closes automatically after 8 seconds. Outgoing calls dialled from OpenDial always open the call page (the user started the call from the app); the **Show full-screen call screen** switch still controls whether incoming calls open automatically in full screen or stay on the notification. The background `InCallService` launch is still kept as a fallback for calls coming from elsewhere.
- **More moved to the bottom of the call page** — the top-right three-dot button is gone. The main control row now has four equal-width glass pills: **Mute · Keypad · Speaker · More**. Tapping **More** highlights the pill, turns its label to **Less** and smoothly expands the extra actions (**Hold / Resume**, **Add call**, **Note**, **Swap**, **Merge** — whichever apply) just above the row, so everything lives in the bottom control area with the red End call pill underneath.
- **Notification panel call shortcuts** — the ongoing-call notification now carries three live shortcuts: **End call**, **Mute / Unmute** and **Speaker on / Speaker off**. On Android 12+ it uses the native call-style notification (prominent system End call button + the two toggle actions with state-aware icons and labels); on Android 7–11 the same three actions appear in the expanded notification. Toggling from the notification calls the same `InCallManager` mute/speaker methods as the in-call screen, so icons, labels, speaker route and mute state stay in sync everywhere — even while the call page is minimised. Incoming-call notifications also use the native call-style Answer/Decline layout on Android 12+.
- **Contact name on the Calling… placeholder** — the call page title now falls back to the locally resolved contact name (then the number) while Telecom resolves caller details, so the placeholder shows a contact name immediately without any network lookup.
- **Verification** — 3 new JVM tests cover the notification status text and the Mute/Speaker action labels + icons (51 tests total), all existing dial-pad, popup, customization and offline guarantees remain, and no new permissions were added (still **no `INTERNET` permission**).

### v2.1.14 (compact phone-first Material 3 dial pad, 28 dp minimum & full customization for both looks)

- **Smaller keys and truly compact popup** — the key-size range now goes down to **28 dp** (28–92 dp, digit **12–40 sp**, letters **6–18 sp**, row/column spacing **0–24 dp**). Instead of stretching edge-to-edge like a desktop panel, the Dock and Classic popups are sized from the 3-column key grid plus a small margin (minimum **276 dp** Dock / **292 dp** Classic, capped at **360 dp** even on tablets/landscape) and stay bottom-anchored over Home as a floating phone card. If a very large key size or padding would not fit the card width, keys shrink just enough so three columns always fit (`util/DialPadLayout.kt`, covered by JVM tests).
- **Mobile-perfect fresh defaults** — new installs and **Reset dial pad to defaults** now use compact Material values: **56 dp keys**, **22 sp digits**, **9 sp letters**, **6 dp** row/column spacing, **16 dp** side padding, **4 dp** top/bottom padding, **34 %** corner roundness, **Tonal** key style and the bundled **Inter** font. Existing saved settings and backups are kept as they are (older backups load their stored values; missing fields use the new defaults), and the new presets give existing users a one-tap way to switch.
- **Five one-tap size presets** — **Mini** (30 dp / 12 sp / 6 sp, 3/3 dp gaps, 14 dp sides, 2/2 dp padding), **Compact** (38 dp / 15 sp / 7 sp, 4/4 dp, 14 dp sides, 3/3 dp), **Normal** (56 dp / 22 sp / 9 sp, 6/6 dp, 16 dp sides, 4/4 dp), **Large** (72 dp / 28 sp / 11 sp, 8/8 dp, 14 dp sides, 6/6 dp) and **XL** (88 dp / 34 sp / 14 sp, 10/10 dp, 10 dp sides, 8/8 dp). Presets are shared by **Settings › Dial pad** and the on-pad **Customize** sheet.
- **Material 3 button, key & popup polish** — keys now use a pressed state layer, ripple, spring press scale and keyboard-tap haptics; key fills/borders for Tonal, Elevated, Outline and Glass derive from the active background preset so they look right in every palette; **Borderless** is a new fifth key style. Call buttons (Dock's notched circular button and Classic's call pill) get a spring press animation, tonal elevation and proper disabled contrast. Classic's number card and bottom Customize · Call · Contacts bar are restyled as compact Material surfaces; Dock's shortcuts are compact 32 dp tonal icon buttons. During a resize drag the `Size N dp` pill appears inline inside the top handle instead of floating over Home's search bar.
- **Every dial pad control now applies to both Dock and Classic** — key **shape** (Circle / Rounded / Square), **corner roundness** (8–50 %), **key style** (Borderless / Tonal / Elevated / Outline / Glass), size, gaps and padding are respected by both looks (and the in-call keypad). The on-pad Customize sheet no longer hides shape/style/corner in Dock.
- **Bundled Inter actually used** — the **Inter** digit font option now maps to the bundled Inter font family (previously it fell back to the system font) and is the new default; Regular, Bold, Mono, Serif, Sans and Pixel remain available. Live previews in Dial pad settings and the Customize sheet use the new compact sizing and palette-aware key styles.
- **Popup behaviour preserved from v2.1.13** — tap outside the card to close, Back closes, the popup never moves when dragged, the top handle still resizes keys (now **28–92 dp**) and saves once on release, the vertical position slider still places it statically (default 100 % bottom), and tall pads scroll inside the card. Clean-room offline guarantees unchanged: no ads, no tracking, **no `INTERNET` permission**; 48 JVM tests pass.

### v2.1.13 (popup dial pad, tap outside to close, fixed position)

- **Dial Pad opens as a popup over Home** — instead of a page with a big header, the dial pad (Dock and Classic) now floats as a rounded, shadowed card over Home. Home's top bar, Recents / Contacts list and bottom navigation stay visible behind a dimmed backdrop, and the separate top **Dial Pad** header pill (back arrow, title and shortcuts) is removed. The popup keeps only compact shortcuts inside the card itself: Contacts / Add to contacts, Customize and Settings on Dock; Settings plus the Customize · Call · Contacts bar on Classic.
- **Tap outside to close** — touching anywhere on the dimmed area above or around the popup closes it immediately (Back still works too). Touches inside the card never fall through to Home, and Home rows stay non-interactive while the popup is open.
- **Fixed popup — dragging never moves it** — the drag-to-position gesture is removed from both looks, so the dial pad no longer shifts up or down when you drag its panel. The top handle still resizes the keys (drag up to grow, drag down to shrink, `Size N dp` badge, saved once on release). The vertical position slider and presets in Dial pad settings still place the popup statically (0 % near the top, 100 % bottom, default bottom); if the keys are taller than the available space the content scrolls inside the popup card.
- **Popup layout details** — the popup sits between the system bars with 12 dp side margins and a rounded floating card; Dock keeps its notched call button and Classic hides Classic-only chrome inside the same card; scrolling is contained inside the card so the area outside stays tappable to dismiss it.
- All v2.1.12 and earlier features remain (live previews on every customization screen, top-edge resize, transparent look over Home, Dock / Classic looks, Settings search, Pixel font, 47 JVM tests); offline-first guarantees unchanged: no ads, no tracking, **no `INTERNET` permission**.

### v2.1.12 (transparent dial pad over Home, drag-to-resize & live previews everywhere)

- **Transparent dial pad over Home** — opening the Dial Pad (Dock or Classic) now draws it over the Home screen instead of an opaque gradient page, so your Recents / Contacts list stays visible behind the pad. Only the dial pad itself (floating header pill, Dock panel, Classic keys, number card and action bar) is opaque; the page between and around it is transparent. Home's top bar and bottom navigation stay hidden while the pad is open so nothing clashes, taps on transparent areas are blocked from reaching Home, and Back returns to Home as before.
- **Drag the top edge to resize the dial pad** — a wide handle at the top of the Dock panel (and the top of the Classic pad block) now resizes the pad directly on the Dial pad screen: drag **up to grow**, drag **down to shrink**. Key size changes from 44 to 92 dp (30 % of the drag distance in dp), and digit / letter sizes scale proportionally inside their supported ranges. A `Size N dp` badge follows the drag; the three values are saved once on release to `dialPadKeySize`, `dialPadDigitSize` and `dialPadLetterSize`. Dragging the rest of the pad still moves it vertically (`Position N%`), and the resize gesture is pure maths in `util/DialPadResize.kt` (covered by JVM tests).
- **Live previews on every customization screen** — every settings and customization screen now shows a live preview that reacts immediately while you change controls:
  - **Dial pad settings & on-pad Customize sheet** — the preview is now pinned under the top bar so it stays visible while sliders move, and it reads the in-progress slider values (size, spacing, padding, corner, vertical position) instead of only saved values. The Dock preview now also shows the operator row, suggestion row, letters and voicemail icon, and respects vertical position, background preset, font and key style.
  - **Customize call screen** — sticky call-screen preview applies your real background blur and tint live, with a crisp sample incoming-call overlay on top.
  - **Appearance** — live theme + accent preview card (mini OpenDial screen) that re-colours instantly with theme mode and accent palette changes.
  - **Answering style & Call pick gesture** — pinned miniature incoming-call preview with caller, status and the actual controls for the selected style and effective gesture (buttons, banner, glow, aura, compact, fullscreen / Google sizes, swipe hints, slide-up + decline).
  - **Personalize** — incoming-call preview reflecting the chosen answering style and call pick gesture.
  - **App icon** — home-screen tile preview of the selected icon.
  - **Call status** — preview of the status chip on a mock call screen, both at the top of Call status and inside the emoji/text editor while you pick an emoji and type text.
  - **Call profiles** — live summary card with name, days, time window, vibrate and rejection rule while editing.
  - **Call groups** — live summary card with group name, member avatars and background / ringtone labels.
  - **Auto redial** — mock countdown notification reflecting the on/off switch, interval and maximum attempts.
  - **After Call Options** — preview card showing that the call screen closes after a call, plus the voicemail shortcut.
  - **Speed dial** — mini 1–9 keypad preview showing which keys are assigned to which contact.
- **Shared gesture resolver** — the effective-gesture logic used by the in-call screen is now a shared pure helper (`util/AnswerGestureResolve.kt`) so previews always match the real incoming-call controls; covered by JVM tests.
- **JVM tests:** `DialPadResizeTest` (drag up/down, clamping, proportional digit/letter scaling) and `AnswerGestureResolveTest` (explicit gesture wins, style-follows rules, labels) — 47 JVM tests total.
- All v2.1.11 and earlier features remain; offline-first guarantees unchanged: no ads, no tracking, **no `INTERNET` permission**.

### v2.1.11 (Dock dial pad, drag-to-position, Settings search & Dial pad consolidation)

- **Dock dial pad look (new default)** — the Dial pad now opens as a single rounded dark/light panel docked at the bottom of the screen, matching the reference layout: a subtle grabber, optional operator/SIM name, a centred number row with copy and a red backspace, borderless 4×3 keys (`1`–`9`, `*`, `0`, `#`) and a green circular call button sitting in a curved notch at the bottom of the panel. The panel follows the chosen background preset (Default is pure black in dark mode and soft blue-white in light mode; White/Sky/Azure/Mint/Lavender/Warm/Accent/Midnight recolor the page and panel). Header shortcuts: back, Customize, Contacts/Add to contacts and Dial pad settings.
- **Classic look still available** — Settings › Dial pad › Look switches between **Dock** and **Classic** (the previous full-grid layout with key shape, key style, corner roundness and the bottom Customize · Call · Contacts bar). Classic-only controls are labelled “Classic look” and remain editable.
- **Drag-to-position** — drag the dial pad panel (Dock) or pad block (Classic) up or down directly on the Dial pad screen. A small `Position NN%` badge follows the drag; the value is saved once on release to `dialPadVerticalPosition` (0–100, default 100 = bottom). When the pad fits the screen, scrolling is disabled during drag; when it is taller than the screen it scrolls instead. The Position on screen section in Dial pad settings shows the same value, presets and a drag hint.
- **Settings search bar** — the Settings screen now has a rounded search field under the top bar. Every setting is searchable by title, subtitle, section name and synonyms/keywords (for example `dialpad`, `keypad`, `tone`, `vibration`, `colour`, `pixel`, `drag`, `backup`, `blocked`); matching is case-insensitive and every word must match. Results stay grouped under their section headings, and a clear button resets the list. Dial pad sub-settings (look, background, key/digit/letter size, spacing, padding, vertical position, key shape/style/corner, digit font, switches, reset) appear as search-only results that deep-link into the matching group on the Dial pad screen and briefly highlight it.
- **All dial pad settings in one place** — the main Settings list now has a single **Dial pad** row (summary: look · font · key size · position); the duplicate Dial pad tone and Operator/SIM rows moved inside **Settings › Dial pad**, which is grouped into Look, Background, Size, Spacing between keys, Padding around the keypad, Position on screen, Key shape · Classic look, Key style · Classic look, Digit font, Keys & feedback and Reset.
- **Pixel digit font** — new **Pixel** option in the digit font picker (Dial pad settings, on-pad Customize sheet, Dial pad and in-call keypad) using the open-source Silkscreen font (SIL OFL 1.1, attributed in `THIRD_PARTY_NOTICES.md`). Dock look defaults to Pixel with letters and the suggestion row off; Classic keeps every previous option.
- **On-pad Customize sheet updated** — adds a Dial pad look selector, shows the Dock live preview when Dock is active, adds the Pixel font, and hides Classic-only shape/style/corner controls while Dock is selected (with a hint pointing to Classic / All settings).
- **Saved in backups & reset** — `dialPadLook` is normalized (`dock` / `classic`), serialized and parsed with safe defaults; older backups load as Dock with Pixel font, letters/suggestion off and position 100 %. Reset dial pad to defaults restores the new Dock defaults. New JVM tests cover `dialPadLook`, the Pixel font fallback and the Settings search matcher (`SettingsSearchTest`).
- All v2.1.10 and earlier features remain; offline-first guarantees unchanged: no ads, no tracking, **no `INTERNET` permission**.

### v2.1.10 (JVM unit tests + CI test job)

- **Automated JVM unit tests** under `app/src/test/java/com/danish/opendial/` using JUnit 4.13.2 and a real `org.json` test dependency — no Robolectric, emulator or network required:
  - `util/PhoneUtilsTest.kt` — number normalisation (formatting stripped, last-10-digits matching for country codes / leading 0, empty input), `looksLikeNumber`, duration formatting, 12-hour labels and day-summary masks.
  - `data/CustomizationStoreTest.kt` — safe defaults for empty/missing settings, clamping of every dial-pad range (key 44–92 dp, digit 16–40 sp, letters 8–18 sp, gaps 2–24 dp, paddings 0–40 dp, corner 8–50 %, vertical position 0–100), fallback for unknown styles/fonts/backgrounds/icons, full 37-field JSON round-trip, older backups without v2.1.8/v2.1.9 fields loading with defaults, contacts/groups/profiles/blocked parsing and `keyOf` normalisation.
  - `data/BackupManagerTest.kt` — pure backup builder/parser round-trip (favourites, speed dial, notes, gradient/image background metadata, customization, uiPrefs, recently deleted, theme), trimming/filtering rules (speed-dial entries must match a favourite, blank notes/favourites skipped), schema 1 acceptance, schema 3 / wrong-app / malformed-JSON rejection, theme fallback, missing `uiPrefs` fields and the 2,000-favourite cap.
- **Testable backup core:** backup document building (`buildBackupJson`) and validation/parsing (`parseBackup`) are pure internal functions used by `BackupManager.export` / `import`; `CustomizationStore.normalizeSettings` / `parseData` / `dataToJson` are internal for tests. On-device behaviour is unchanged.
- **CI:** new **Unit tests (JVM)** job in `.github/workflows/android.yml` runs `./gradlew testDebugUnitTest --no-daemon --console=plain` and uploads the HTML/XML reports as the `opendial-unit-test-report` artifact on every push / PR.
- **Repo guards:** `tools/repo_checks.py` adds a 9th check confirming `testImplementation` dependencies, at least 3 JVM test files and the `testDebugUnitTest` workflow step are present (15 checks total).
- All v2.1.9 and earlier features remain; offline-first guarantees unchanged: no ads, no tracking, **no `INTERNET` permission**.

### v2.1.9 (move the Dial Pad from top to bottom)

- **Vertical position control — Top to Bottom** in both the on-pad **Customize** bottom sheet and **Settings › Dial Pad**:
  - Five one-tap chips: **Top** (0 %), **Upper** (25 %), **Center** (50 %), **Lower** (75 %), **Bottom** (100 %).
  - **Top to bottom** slider from 0 % to 100 % in 5 % steps (label shows the current percentage).
  - The whole pad block — number card, suggestion row and key grid — glides inside the free space between the header and the bottom action bar (Customize · Call · Contacts buttons stay pinned at the bottom). 0 % is the original top-aligned layout; 50 % centres the pad; 100 % parks it right above the action bar. When the pad is taller than the available space (very large keys, small screens or landscape) it stays scrollable instead of overlapping.
  - Works together with top/bottom key padding, number-card/suggestion switches, size presets and all other style settings; live previews in both screens hint the move.
  - Saved as `dialPadVerticalPosition` (0–100, default 0) in `customization.settings`, included in local backups, and restored to 0 % (Top) by **Reset dial pad to defaults**. Older backups without the field load as Top.
- All v2.1.8 features remain: bigger auto-scaling Customize preview with preset pulse, 6 digit fonts, Show number card / Show suggestion row switches, in-call keypad following the Dial Pad background preset and digit font, and repository tooling (CodeRabbit config, Dependabot, repo guards, Android Lint report workflow).
- Offline-first guarantees unchanged: no ads, no tracking, **no `INTERNET` permission**.

### v2.1.8 (bigger preview, in-call keypad presets, fonts, visibility switches & repo tooling)

- **Larger live preview in the Customize sheet** — the preview now scales itself automatically from 35 % up to 84 % based on your chosen key size, gaps and side padding so it fits the sheet width without horizontal scrolling; the header shows `Preview · <preset or Custom> · <scale>%`.
- **Preset apply pulse** — tapping Compact / Normal / Large / Extra large gives the preview a short 240 ms scale pulse (0.94 → 1.0) so the change is easy to see.
- **6 digit fonts** in both the on-pad Customize sheet and Settings › Dial Pad: **Default** (Inter Medium), **Regular**, **Bold**, **Mono**, **Serif** and **Sans** — applied to the Dial Pad digits, the number card/typed draft, the preview and the in-call keypad.
- **Show number card** and **Show suggestion row** switches — hide the white number card (a slim centred draft line appears only while a number is typed so you still see what you dial) and/or hide the contact suggestion / add-to-contacts / offline hint row under it.
- **In-call keypad now matches the Dial Pad background preset and digit font** — the bottom-sheet keypad uses the same gradient palette (Default/White/Sky/Azure/Mint/Lavender/Warm/Accent/Midnight), recoloured text/keys/backspace/end/speaker controls, chosen shape, corner, key style, spacing, letters and digit font (key size still capped at 52–64 dp so all rows fit).
- **Customization saved in backups** — `dialPadFont`, `dialPadShowNumberCard` and `dialPadShowSuggestion` are normalized, serialized and parsed with safe defaults; older backups load with Default font and both rows shown. Reset restores all three.
- **Repository tooling** — `.coderabbit.yaml` (offline/clean-room/Compose-focused review instructions for CodeRabbit), `.github/dependabot.yml` (weekly Gradle + GitHub Actions updates), `.github/workflows/code-quality.yml` (runs `tools/repo_checks.py` and an informational Android Lint report) and `tools/repo_checks.py` (local/CI guard for no INTERNET permission, forbidden network/ads deps, clean-room naming, version sync, secrets/binaries and dial pad settings persistence).
- **Clean-up:** internal typography helper renamed to a neutral name (no third-party brand identifiers in source).
- Offline-first guarantees unchanged: no ads, no tracking, **no `INTERNET` permission**.

### v2.1.7 (bottom customization panel on the Dial Pad)

- **Customize button on the Dial Pad** — a small style button now sits at the bottom-left of the Dial Pad, balancing the call pill and contacts/add-contact button. Tapping it opens a rounded **bottom-sheet panel** over the pad with a live scaled preview (2-row key grid + number) that updates as you drag.
- **One-tap dial pad size presets** — **Compact** (48 dp keys, 16 sp digits, tight 4/4 dp spacing, 12 dp side padding), **Normal** (68 dp / 24 sp / 8/8 dp / 20 dp), **Large** (80 dp / 28 sp / 10/10 dp / 16 dp) and **Extra large** (90 dp / 32 sp / 12/12 dp / 12 dp). Any mismatch highlights no preset, and sliders fine-tune from there.
- **Everything adjustable from the bottom panel:**
  - Key size **44–92 dp** (lower minimum than before so the pad can go truly small), digit size **16–40 sp**, letters size 8–18 sp, corner roundness 8–50 %.
  - Row spacing 2–24 dp, column spacing 2–24 dp, left/right padding 0–40 dp, top padding 0–40 dp, bottom padding 0–40 dp.
  - 9 background presets (Default, White, Sky, Azure, Mint, Lavender, Warm, Accent, Midnight), 3 key shapes, 4 key styles (Elevated, Tonal, Outline, Glass).
  - Show letters, key press vibration and dial pad tone switches.
  - **Reset dial pad to defaults** button and an **All settings** shortcut to the full Dial Pad customization screen.
- **Dial Pad bottom bar rebalanced** — customize circle (46 dp) on the left, call pill (116 × 52 dp) in the centre, contacts/add-contact square (50 dp) on the right; the call pill keeps the brighter enabled state and deeper shadow.
- All existing v2.1.6/v2.1.5 features remain: blue-white app theme, card-style Recents/Contacts/Notes, white nav bar and search pill, white settings list, dial pad background presets, in-call keypad styling and in-call redesign.
- Offline-first guarantees unchanged: no ads, no tracking, **no `INTERNET` permission**.

### v2.1.6 (all-in-one blue-white refresh)

- **Dial pad background presets** — Settings › Dial Pad › Background adds 9 live-previewed options: **Default** (blue-white gradient in light mode, soft dark in dark mode), **White**, **Sky**, **Azure**, **Mint**, **Lavender**, **Warm**, **Accent** (tinted from your chosen accent palette) and **Midnight** (fixed deep-blue dark pad). Text, cards, suggestion row, keys and the bottom call button recolor automatically for contrast, and the preview card shows the chosen background behind the keys.
- **Dial Pad polish** — slightly larger bold "Dial Pad" title, softer key shadows with a faint blue hairline border, wider 108×50 dp call pill with deeper shadow and brighter enabled state, balanced contacts button, and cleaner number-card / suggestion spacing.
- **Blue-white theme everywhere** — new Material 3 palette: soft blue-tinted background `#F8FAFE`, white surfaces, slate-blue secondary text, blue-tinted containers and outlines, plus matching dark/black themes. Accent palettes still override the primary colour.
- **Home, Recents, Contacts, Notes** — white pill search bar with hairline border, white bottom navigation bar with blue accent indicator/icons, and each Recents call, Contact and Note row now sits on a clean white rounded card on the blue-tinted background. Date headers and section letters use the new palette.
- **Settings & inner screens** — Settings uses a pure white list surface with blue section headings; the shared top bar title is semi-bold; all cards, dialogs and pickers pick up the blue-tinted containers automatically.
- **Fixed/cleaned:** day headers no longer use a hard-coded grey; key-style preview swatches follow the selected background; all new background choices are saved and included in local backups. Reset dial pad to defaults restores the Default background.
- Offline-first guarantees unchanged: no ads, no tracking, **no `INTERNET` permission**. v2.1.5, v2.1.4 and earlier features remain included.

### v2.1.5 (cleaner, fully customizable Dial Pad)

- **Country row removed** — the Dial Pad no longer shows a country name/dial code row or country picker; it opens straight into the clean number card, suggestion row and keys.
- **Dial Pad customization on all four sides** in Settings › Dial Pad (or Personalize › Dial pad customization), with a live two-row preview:
  - **Keys:** key size 44–92 dp, digit size 16–40 sp, letters size 8–18 sp, corner roundness 8–50 %.
  - **Spacing:** row spacing 2–24 dp and column spacing 2–24 dp (separately adjustable).
  - **Padding:** left/right padding 0–40 dp, top padding 0–40 dp, bottom padding 0–40 dp.
  - **Key shape:** Circle, Rounded, Square (corner slider controls how round Rounded/Square appear).
  - **Key style:** Elevated (white keys with soft shadow — default), Tonal (soft blue fill), Outline (transparent with border) and Glass (translucent). Background presets were added in v2.1.6 (Default, White, Sky, Azure, Mint, Lavender, Warm, Accent, Midnight).
  - Existing switches kept: Show letters, Key press vibration, Dial pad tone, Operator/SIM name.
- **In-call keypad matches your style** — the bottom-sheet DTMF keypad now uses your chosen shape, corner roundness, key style, column/row spacing and letter/digit sizing (scaled down slightly so all rows fit).
- **Cleaner look** — more breathing room above the number card, softer blue-tinted surfaces, consistent blue accent and white/soft keys; keys shrink automatically only if an extreme custom size would not fit the screen width.
- All new values are saved with the other dial pad settings and included in local backups (`schema v2`). Reset dial pad to defaults restores 68 dp keys, 24 sp digits, 10 sp letters, 8/8 dp spacing, 20/8/8 dp padding, 30 % corner, Rounded shape, Elevated style and the Default background (v2.1.7 also adds the on-pad Customize bottom sheet; the minimum key size is now 44 dp).
- Offline-first guarantees unchanged: no ads, no tracking, **no `INTERNET` permission**. v2.1.4 and earlier features remain included.

### v2.1.4 (fresh dial pad, call screen & in-call keypad)

- **Full-screen Dial Pad** (opened from the FAB, Recents/Contacts dial-pad action or an empty dial intent): header with back button, title and a shortcut to Dial Pad settings; an offline country row; a white number card with blinking cursor, copy and backspace; a contact suggestion / *Add to contacts* / *Offline calling · no internet needed* row; rounded-square soft keys; a pill call button with a secondary contacts/add-contact button; and the operator name when enabled.
- **Offline country selector** — 40 countries with flags and dial codes. Picking a country saves it in preferences/backups and, when the number field is empty, prefills its dial code. The row shows `+code · Offline`; **nothing is looked up online** and the misleading per-minute rate text of commercial dialers is intentionally not copied.
- **Blue is the new default accent** (fresh `#2F7DF6` palette); all 8 accent palettes are still selectable in Appearance. Dial pad keys now default to **Rounded** shape with 68 dp keys, 24 sp digits and 8 dp spacing (all still adjustable in Settings › Dial Pad).
- **Redesigned in-call screen** — azure gradient background when no custom background is assigned, concentric pulsing rings around the contact photo, bold name, glass number chip with phone icon, status chip and timer; three glass pill controls (**Mute**, **Keypad**, **Speaker**), a compact glass row for Hold / Add call / Note / Swap / Merge behind the top-right more button, a red pill end-call button with an "End all calls" action for multi-call, and a top-left glass **minimize** button that sends the call screen to the background while the call keeps running. Your custom backgrounds, blur, tint, contact photo background and answering styles keep working as before.
- **Reference-style in-call keypad sheet** — tapping **Keypad** opens a white rounded-bottom sheet with a close button, the dialled digits (your number until you type), a rounded 4×3 key grid with letters, and a bottom row with backspace, red end-call pill and speaker toggle. DTMF tones play as you tap, `*` / `#` work, backspace deletes digits, and system Back or tapping the scrim closes the sheet.
- **Dial pad keys polish** — `*` and `#` digits now always use the neutral digit colour (accent only on the voicemail icon, `+` and accents), so keys stay clean in every palette.
- Offline-first guarantees unchanged: no ads, no tracking, **no `INTERNET` permission**. Existing v2.1.3 features, v2.1.0–v2.1.2 fixes and v2.0.x behaviour remain included.

### v2.1.3 (call pick gestures, adjustable dial pad, more customization)

- **Call pick gestures — 7 options** in Settings › Call, Personalize and Answering styles: *Match answering style* (default), *Tap buttons*, *Swipe up* (up = answer, down = decline), *Swipe right* (right = answer, left = decline), *Swipe left* (left = answer, right = decline), *Any direction* (up/right = answer, down/left = decline) and *Slide up + Decline button*. Gestures work over any answering style, with direction hints and a draggable answer knob.
- **Dial pad size & style screen** (Settings › Dial Pad or Personalize) with a live preview: key size 56–88 dp, digit size 20–38 sp, key spacing 4–18 dp, key shape (Circle / Rounded / Square), show letters toggle and key press vibration toggle. Changes apply to the dial pad immediately and are saved in backups.
- **Accent colour picker** in Appearance with 8 palettes (Rose default, Blue, Green, Purple, Orange, Teal, Red, Graphite); button, highlight and heading colours update across the app.
- **More switches now actually work:** Swipe right to call / left to delete in Recents (left swipe originally opened a text; changed to delete in v2.1.22), screen flash pulse on incoming calls, Flip to silence (accelerometer), contact photo as call-screen background when no custom background is assigned, and disable proximity sensor during earpiece calls. All preferences (including the new ones) are included in local backups.
- **UI text and copy:** unchanged offline-first behaviour — no ads, no tracking, **no `INTERNET` permission**.

### v2.1.2 (fresh dial pad)

- **Redesigned dial pad** — circular 72 dp keys with 29 sp digits and spaced 11 sp letters, subtle tonal sheet, no divider lines and no long instruction paragraph.
- **Subtle colour accents** — voicemail icon on 1, `+` on 0 and the `*` / `#` keys use the pink accent; all other digits stay clean and neutral.
- **Livelier but calmer** — keys shrink slightly on press with ripple + keyboard tap haptic, typed numbers show at 32 sp with a soft "Enter a number" placeholder when empty, and the call button is a round green button with a shadow that only lights up once a number is entered.
- v2.1.1 fixes included: search bar and all top bars respect the status-bar inset, polished search pill, cleaner Recents buttons.

### v2.1.1 (search bar & layout fixes)

- **Search bar no longer hides under the status bar.** The home search pill and every inner screen's top bar now respect the system status-bar inset.
- **Easier search bar** — 52 dp tall pill with a magnifier icon and muted placeholder, larger 44 dp touch targets, active state highlighted with a pink outline, keyboard opens automatically with a Search action, and a clear (×) button appears while typing.
- **Fixed inner-screen top bars** — Settings, drawer sub-screens and editors no longer draw their title under the status bar.
- **Cleaner Recents** — the trash button only appears when calls are selected (no more accidental one-tap "delete all"), and the dial pad button is hidden during selection so the list is never covered by two buttons.
- v2.1.0 UI refresh: pink Material 3 palette, Inter font, preference-style settings, flat drawer, outline/filled bottom tabs, Jolt-like dial pad and flat Recents/Notes lists, 2-column Favourites grid.

### v2.1.0 (UI refresh)

- **Same pink Material 3 palette and typography** — primary `#BC0049`, accent `#FF365A`, surfaces `#FCFCFC` / `#1C1C1C` and the Inter font family, in light, dark and a new pure-black dark mode.
- **Settings rebuilt as a classic preference list** — plain 26 dp icons (no circular bubbles), pink category headings and the same five sections (Appearance, Dial Pad, OpenDial Configuration, Call, Others) with material icons and grey summaries. Default-dialer, permission and call-screening setup rows appear automatically under Setup when something needs attention.
- **Drawer, search bar, bottom navigation and dial pad restyled** — flat drawer with the same item order and "Having trouble or issue?" card; filled 50 dp-rounded search pill; outline/filled Notes · Favourites · Recents · Contacts tabs; dial pad with 28 dp pill keys, 30 sp digits, 12 sp letters, voicemail icon on 1, `+` on 0 and the green Material call button.
- **Recents, Favourites and Notes** — flat white call list with date and coloured call-type arrow, tap to expand circular Call / Contact / Message / History actions; 2-column Favourites grid; flat Notes list with reminder chip.
- **New switches wired to behavior** — Dial pad tone (actually mutes DTMF tones), Operator/SIM name (shows carrier under the dial pad), Theme, Call screen blur, Black theme, Full screen calls, Use OpenDial ringtone, Auto redial.
- Default dialer fix from v2.0.1 included (DIAL/CALL_BUTTON filters, empty-dial opens keypad).

### v2.0.1 (default dialer fix)

- **Default dialer role now qualifies on Android 10+.** The app was missing the required `ACTION_DIAL` intent-filter *without* a phone number, which is one of the components Android's `RoleManager.ROLE_DIALER` checks. Added it (plus `CALL_BUTTON`), so the "Set as default dialer" prompt now succeeds. Opening OpenDial via `DIAL` without a number shows the keypad.
- If an OEM has no role controller, the Set button falls back to the system **Default apps** screen.

### v2.0.0

- **New home experience** — Notes · Favourites · Recents · Contacts bottom navigation (Recents opens by default), top search pill with menu, filter and call groups, dial-pad bottom sheet, FABs and a full left navigation drawer.
- **Call-screen studio** — 12 built-in gradients, custom image or looping video backgrounds, per-call blur and tint, applied per contact, group or time profile.
- **Personalization** — 12 selectable app icons, 12 answering styles, app ringer on/off, default app ringtone, custom contact ringtones and video ringtones with audio.
- **Call management** — blocked numbers, time/day call profiles with reject-unknown / reject-all rules, auto-redial with retry limit and cancel notification, speed dial 2–9.
- **Call status** — local emoji + text status for contacts, shown on the open call screen.
- **Notes that remind you** — call notes with date/time reminders (re-armed after reboot), add-note and remind-me from the call screen.
- **After-call options** — automatic call-page close when a call ends, voicemail shortcut, full-screen-after-answer toggle; add-note and remind-me stay on the call screen.
- **Richer in-call screen** — DTMF keypad, hold, mute, speaker, add call, merge, swap, call-waiting sound, call reject messages, vibrate on answer, custom backgrounds and ringtones.
- **Upgraded local backup** — schema v2 JSON (still imports v1.0.0 backups) covering favourites, speed dial, notes + reminders, theme, background, call statuses, groups, profiles, blocked numbers, app settings and recently deleted calls.

---

## Features

### Home & calling

| Area | What OpenDial does |
| --- | --- |
| **Bottom navigation** | **Notes**, **Favourites**, **Recents** (default), **Contacts** — in a blue Material 3 theme (8 accent palettes) with light, dark and system modes. |
| **Search** | Top search pill — searches contacts, notes and numbers across all tabs, with dial-any-number card. |
| **Dial pad** | **Compact phone-first popup Dial Pad over Home** — a grid-sized floating Material card over dimmed Home (minimum 276 dp Dock / 292 dp Classic, max 360 dp, bottom-anchored by default). Tap anywhere outside the card to close it; Home rows stay non-interactive while open; the popup stays fixed when dragged. Two looks: **Dock** (default — compact Contacts / Customize / Settings shortcuts, top resize handle, optional operator name, number row with copy and red backspace, 4×3 keys, green circular call button in a bottom notch) and **Classic** (number card, contact suggestion / add-to-contacts, key grid, Material Customize · Call · Contacts bottom bar). **Drag the top handle up or down to resize** keys (28–92 dp; digits 12–40 sp, letters 6–18 sp scale proportionally; inline `Size N dp` pill; saved on release). **Settings › Dial pad** and the on-pad **Customize** sheet share a pinned live preview: vertical position 0–100 % (static placement), key size 28–92 dp with **Mini / Compact / Normal / Large / XL** presets and fresh default 56 dp, digit 12–40 sp, letters 6–18 sp, corner roundness 8–50 %, row/column spacing 0–24 dp, left/right/top/bottom padding 0–40 dp, Circle / Rounded / Square shape, five key styles (Borderless / Tonal / Elevated / Outline / Glass) applied to **both looks**, nine background presets (Default / White / Sky / Azure / Mint / Lavender / Warm / Accent / Midnight), seven digit fonts (Inter / Regular / Bold / Mono / Serif / Sans / Pixel), show letters, show number card, show suggestion row, key vibration, dial pad tone, operator/SIM name. Default fresh-install look: 56 dp keys, 22 sp digits, 9 sp letters, 6/6 dp gaps, 16 dp sides, 4/4 dp padding, 34 % corner, Tonal style, Inter font. In-call keypad follows the background preset, shape, corner, key style, spacing, letters and digit font. Long-press `0` for `+`, `1` for voicemail, `2`–`9` for speed dial, DTMF tones. |
| **Recents** | Full device call log in the v2.1.23 card layout: navy **Today** pill day headers and dark rounded call cards with gradient avatars, bold caller name, coloured call-type subtitle (Outgoing call / Incoming call / Missed call / …), time with the green arrow and a circular call button on the right. Tap a call to expand circular quick actions: **Profile** (also opens by tapping the row avatar; works for saved and unsaved numbers), **Message**, and **History** — which opens that number's History screen (also reachable via Profile › Call history › View all) with the same Recents-style day pills and call cards as v2.1.27, and each call's recording shown directly under its matching call card (unmatched recordings stay under **Recordings** at the bottom). Swipe right to call, swipe left to delete to **Recently deleted**; long-press for multi-select delete; filter (All / Missed / Incoming / Outgoing); and a "Make OpenDial your default dialer" banner when not default. |
| **Contacts & Favourites** | Searchable contacts in the v2.1.24 card layout, grouped **A–Z** with a final **`#`** section for numbers, symbols and non-Latin names (v2.1.25): navy A–Z pill section headers, dark rounded cards with gradient avatars, bold name + number subtitle and a circular call button (tap the card to open the contact). Favourites grid with tap-to-call, favourite starring, contact detail with call, message, history, note, custom background / ringtone / call status / group. |
| **Notes** | Local SQLite notes linked to a name/number, searchable, editable, callable; optional date & time reminder notification. |
| **Recently deleted** | Deleted call log entries are kept in a local recycle bin (retention configurable in Settings, default 30 days) and can be restored to the system call log. |
| **Call recording (best effort)** | v2.1.25: **More → Record / Stop** during an active call, red **Recording · mm:ss** pill on the call page, automatic stop when the call ends, `.m4a` files saved in app-specific storage through `MediaRecorder` (microphone, AAC; no storage permission). **Recordings** in the drawer lists recordings with date/size and plays or deletes them; a number's recordings also appear in its **History** screen from the Recents **History** quick action (v2.1.26), matched by number or saved contact name, and since v2.1.27 each recording sits directly under the call card from the time it was recorded. Microphone permission is requested only on the first Record tap. Because Android 9+ blocks third-party apps from the cellular call audio stream, capture is microphone-based and may record only one side or be blocked on some devices/OEMs — keep Speaker on for the best chance of capturing both sides. |
| **Default dialer** | Full `InCallService` with full-screen incoming and **outgoing** call UI — when OpenDial is the default Phone app, outgoing calls are placed directly through `TelecomManager.placeCall` and the call page opens immediately with a Calling… placeholder while Telecom connects — answer styles, reject with message, hold, mute, speaker, add call, merge, swap, live timer, glass-pill call controls with **Mute · Keypad · Speaker · More** in the bottom row (extra Hold / Add call / Note / Record / Swap / Merge expand above it), a white bottom-sheet DTMF keypad (the old top-left minimize button was removed in v2.1.27). Incoming ringing calls use the native call-style Answer / Decline notification on Android 12+; the ongoing-call notification is posted via `startForeground()` on the `phoneCall` in-call service (own quiet default-importance channel, **no full-screen intent**) so the native Android 12+ call-style card with **Speaker · Mute / Unmute · Hang up** pills stays in the notification panel. If the platform blocks the foreground start or rejects CallStyle, OpenDial posts the custom RemoteViews pill card through `NotificationManagerCompat` (also no full-screen intent); Android 7–11 uses that RemoteViews card. |
| **Dual-SIM aware** | Calls go through Telecom using the system default SIM; call log shows the SIM/account label where Android provides it. |

### Call customization (all unlocked)

| Area | What OpenDial does |
| --- | --- |
| **Call-screen backgrounds** | **12 built-in gradients** (Rose, Sunset, Violet, Ocean, Mint, Peach, Midnight, Lime, Coral, Lavender, Sky, Graphite) plus your own photo or looping video. Assigned to the default call screen, a contact, a group or a time profile. |
| **Blur & tint** | Per-background blur (default 8) and dark tint (default 35 %) sliders. Blur uses Android 12+ RenderEffect; older versions show the unblurred image. |
| **Answering styles** | 14 styles — Two button, Swipe up, Glide, Simple you, Glow light, Aura, Classic, Material, Compact, Banner, Fullscreen, Google, **Liquid Glass** and **Slider** (both beta v2.1.30-beta.2). |
| **Call pick gestures** | Match answering style (default), Tap buttons, Swipe up, Swipe right, Swipe left, Any direction (up/right answer · down/left decline), or Slide up + Decline button — works with every answering style. |
| **Ringtones** | Custom audio ringtone per contact / group / profile, default app ringtone, video ringtones (muted looping video with its own audio), app ringer on/off, vibrate on answer. |
| **Call status** | Emoji + short text per contact, displayed on the open call screen — stored and matched entirely on-device. |
| **Call groups** | Named groups of contacts that share one call-screen background and ringtone. |
| **Call profiles** | Time-and-day profiles (e.g. 22:00–07:00) with background, ringtone, vibrate and rejection rules: none / reject unknown callers / reject all calls. |
| **Blocked numbers** | Local blocklist enforced by OpenDial's `CallScreeningService` (requires the Call screening role on Android 10+). |
| **Auto redial** | When a call ends quickly, redial after 1 / 2 / 5 seconds up to a chosen retry count, with a cancel notification. |
| **Personalize** | 12 app icons (Default, Black, Blue, Gradient, Green, Minimal, KitKat, Kitty, One, White Blue, Pixel, Rose), answering style, call pick gesture, dial pad size & style, app ringer and default ringtone. |
| **After-call options** | Call page closes automatically when a call ends (default, no after-call summary screen); optional beta **Call-ended summary** switch (off by default) shows duration, recording status and Call back · Add note · Save number · Done after a call; voicemail number, full-screen-after-answer. |
| **In-call options** | Call-waiting sound (Default / Beep / Vibrate / Silent), hold, mute, speaker, add call, merge, swap, DTMF, add note, remind me, call reject messages, **Record / Stop** (v2.1.25, microphone-based, optional permission); More (Hold / Add call / Note / Record / Swap / Merge) sits at the bottom next to Mute · Keypad · Speaker, and mute/speaker/end can also be controlled from the ongoing-call notification card in the notification panel. |
| **Live previews** | Every customization screen shows a live preview while you change controls: Dial pad settings & Customize sheet (pinned scaled preview with in-progress slider values), Customize call screen (real blur/tint), Appearance (theme + accent), Personalize, Answering style & Call pick gesture (animated liquid-glass mini incoming-call controls since v2.1.28/29 — the glowing answer knob loops the selected swipe gesture direction, the caller ring pulses, and Glow light / Aura halos pulse with the same timings as the real call screen — plus beta v2.1.30-beta.2 animated miniature versions of the reference-image layouts — grey Slider track with red ↔ green knob, dark-ring Glow light + red Decline pill, Glide slide-to-answer bar, minimal white Swipe up / Simple you knob with italic hints and Message chip, Banner chips + pill, and Liquid Glass shimmering pills), App icon, Call status (including inside the status editor), Call profiles, Call groups, Auto redial notification, After Call Options (summary ON/OFF preview) and Speed dial. |
| **Settings** | Live **search bar** (matches titles, subtitles, sections and keywords; dial pad sub-settings deep-link to their group), theme, black theme, 8 accent colour palettes, default background, single **Dial pad** entry (look, background, size, spacing, padding, position, key shape/style, font, switches, reset), call pick gesture, wired call switches (swipe to call/delete, flash alerts, flip to silence, contact image background, proximity off, auto redial), permissions, default dialer, call screening role, reset to defaults, backup & restore, privacy, about. |

### Paid in the original → free & offline in OpenDial

| Commercial dialer feature | OpenDial v2.0.0 |
| --- | --- |
| Subscription / trial / coins for custom call screens | **Removed** — every style, gradient, icon and setting is free from first launch. |
| Reward ads / ad-free purchase | **Removed** — no ads, no ad SDK, no purchase flow. |
| Online wallpaper catalog (Pexels / Unsplash) | **12 built-in gradients** + local photo/video picker from your own gallery (no network catalog). |
| Cloud / Drive backup (paid tier) | **Local SAF backup & restore** to any file location you choose, including your own cloud-synced folder. |
| Online caller status | **Local call status** (emoji + text) per contact. |
| Referral / affiliate program | **Removed.** |
| OTP / call-status / sign-in backend | **Removed** — no account, no backend, no `INTERNET` permission. |

---

## Privacy by design

- **No `INTERNET` permission.** The APK is technically unable to send your data anywhere.
- **No ads, no analytics, no crash reporters, no tracking, no backend, no account.**
- Contacts, call log, notes, call statuses and preferences are read and stored on-device only.
- Optional call recordings (v2.1.25) are captured from the microphone only when you tap Record during a call and saved as `.m4a` files in OpenDial's private app-specific storage — never uploaded, not included in backups, and removed when you delete them or uninstall the app.
- Android automatic cloud backup (`allowBackup="false"`), cleartext traffic and screenshots-in-recents are disabled.
- Only the necessary components are exported: the launcher aliases, the `InCallService`, the `CallScreeningService`, and the boot receiver (protected system broadcasts only).

---

## Screenshots

Screenshots are not included yet — they will be added after on-device testing across Android versions. Contributions welcome.

---

## Install

### From GitHub Releases

Download the latest `OpenDial-<version>.apk` from the [Releases page](https://github.com/Danish797035/opendial/releases) and sideload it. Release APKs are signed with the Android debug/test key so they install directly; if you plan to distribute your own builds, sign them with your own keystore.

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
./gradlew testDebugUnitTest  # JVM unit tests -> report in app/build/reports/tests/testDebugUnitTest/
```

Create `local.properties` with `sdk.dir=/path/to/Android/Sdk` if `ANDROID_HOME` is not set.

Repository guards (offline promise, forbidden dependencies, clean-room naming, version sync, secrets/binaries, dial-pad settings persistence, unit-test wiring):

```bash
python3 tools/repo_checks.py
```

CI runs the debug build and the JVM unit tests in `.github/workflows/android.yml`, the repository guards plus Android Lint (report-only) in `.github/workflows/code-quality.yml`, and Dependabot checks Gradle and GitHub Actions weekly; `.coderabbit.yaml` configures CodeRabbit reviews once the CodeRabbit GitHub App is enabled for the repository.

### First run

1. Open **OpenDial** — the Recents tab shows a banner to set OpenDial as your default dialer.
2. Tap **Set** and confirm the Android prompt (Settings → Setup does the same). The default dialer role unlocks the custom call screen, blocking and call log editing.
3. Grant the runtime permissions when asked: Contacts, Call log, Phone (and Notifications on Android 13+).
4. In **Settings → Call screening access**, grant the Call screening role so blocked numbers and profile reject rules can act (Android 10+).
5. Open the ☰ menu to customize the call screen, answering style, app icon, call statuses, profiles, blocked numbers, auto redial, voicemail and backup.

On some OEM ROMs (Xiaomi/HyperOS, OPPO/ColorOS, vivo, One UI) you may also need to allow **auto-start** or disable **battery optimisation** for OpenDial so incoming calls wake the in-call screen reliably.

---

## Tech stack

- **Language:** Kotlin 2.4.21
- **UI:** Jetpack Compose (BOM 2026.09.00) + Material 3
- **Build:** Android Gradle Plugin 9.5.1, Gradle 9.9.0 (wrapper included)
- **SDK:** compileSdk/targetSdk 37, minSdk 24 (Android 7.0+)
- **Storage:** `SQLiteOpenHelper` (notes, recently deleted), `SharedPreferences` (favourites, speed dial, theme, customizations, profiles), app-private files (background image/video, ringtones, video ringtones). No Room, Hilt, Coil, ExoPlayer or other heavy dependencies — the entire UI is Compose with hand-written vector icons and `AndroidView` VideoView/ImageView for media previews.
- **Architecture:** single-activity Compose app with a saveable route stack + `InCallService` + `CallScreeningService`; repositories are plain objects; one `AndroidViewModel` holds Compose state for the main app and `InCallManager` bridges Telecom `Call` objects to the in-call UI.

### Project layout

```
app/src/main/java/com/danish/opendial/
├── MainActivity.kt            # Compose host: tabs, search, drawer, route stack, sheets
├── InCallActivity.kt          # Full-screen in-call activity (showWhenLocked)
├── DialerViewModel.kt         # UI state + actions for the main app
├── BuildConfigInfo.kt         # Version constants
├── (repo root) tools/repo_checks.py  # Offline / clean-room / version / secrets / test guards
├── (repo root) app/src/test/java/com/danish/opendial/  # JVM unit tests (PhoneUtils, CustomizationStore, BackupManager, SettingsSearch, DialPadResize + DialPadLayout, AnswerGestureResolve, CallNotificationCopy, RecentsSwipe, RecentsStyle, ContactSections, RecordingNaming)
├── call/
│   ├── OpenDialInCallService.kt      # Telecom InCallService (calls, custom ringer, phoneCall foreground notification)
│   ├── OpenDialCallScreeningService.kt # Blocked numbers + profile reject rules
│   ├── InCallManager.kt              # Observable bridge between Call objects and Compose
│   ├── CallAutoRedial.kt             # Auto redial scheduler + cancel notification
│   ├── CallNotifications.kt          # Ringing liquid-glass RemoteViews card + foreground-service ongoing CallStyle / RemoteViews fallback (Speaker, Mute, Hang up)
│   ├── CallNotificationCopy.kt       # Pure notification copy/icon/style rules (JVM tested)
│   ├── CallRecorder.kt               # Best-effort microphone call recorder (MediaRecorder → local .m4a)
│   └── CallActionReceiver.kt         # Notification action handler (answer, decline, hang up, mute, speaker)
├── data/
│   ├── Models.kt, PrefsStore.kt, ContactsRepository.kt, CallLogRepository.kt
│   ├── CustomizationStore.kt  # Backgrounds, ringtones, status, groups, profiles, blocked, settings
│   ├── NotesRepository.kt     # SQLite notes + reminders
│   ├── RecentlyDeletedRepository.kt # SQLite recycle bin for call log entries
│   ├── BackgroundManager.kt   # Copies picked image/video into private storage
│   ├── RecordingsRepository.kt # Lists/deletes local call recordings, filters by number/contact name
│   └── BackupManager.kt       # SAF JSON export / validated import (schema v2, v1 compatible)
├── ui/
│   ├── HomeScreens.kt         # Notes, Favourites, Recents, Contacts tabs, search, dialpad, note editor
│   ├── ContactDetailScreen.kt # Contact detail, per-number history (call history + recordings), customization shortcuts
│   ├── CustomizeScreens.kt    # Customize call screen, Personalize, styles, icons, status,
│   │                          #   manage calls, profiles, groups, blocked, auto redial, speed dial
│   ├── SettingsScreens.kt     # Settings hub, appearance, backup, recently deleted, privacy, about
│   ├── Pickers.kt             # Gradient / image / video / ringtone pickers
│   ├── InCallScreen.kt        # In-call UI: styles, backgrounds, video ringtone, controls, recording + timer
│   ├── RecordingsScreen.kt    # Local recordings list, play/stop playback and delete
│   ├── DialPadScreen.kt       # Popup dial pad host + Classic look (background presets, fonts, visibility)
│   ├── DialPadDockScreen.kt   # Dock popup dial pad, top-edge resize, Dock preview
│   ├── DialPadComponents.kt   # Shared size presets, Material call button, inline resize handle
│   ├── DialPadStyles.kt       # Background presets, key style labels, Dock palette/shape, operator label
│   ├── DialPadCustomizeSheet.kt # On-pad bottom-sheet customizer + size presets
│   ├── DialPadSettingsScreen.kt # Grouped dial pad settings page with search deep-link focus
│   ├── LiquidGlass.kt         # Shared liquid-glass surface & coloured button fill modifiers (call screen + previews)
│   ├── LivePreviews.kt        # Shared live preview cards (animated incoming-call gesture/style preview, theme, icon, status, profile, group, redial, after-call, speed dial)
│   ├── components/            # Wallpapers, avatars, CallBackgroundView, rows, dialogs
│   └── theme/                 # Material 3 theme (blue default, 8 accent palettes)
└── util/
    ├── PhoneUtils.kt          # Calling, formatting, number normalisation
    ├── SystemState.kt         # Permissions, default-dialer and call-screening helpers
    ├── AppIcons.kt            # Launcher icon alias switching
    ├── SettingsSearch.kt      # Case-insensitive multi-word Settings search matcher
    ├── DialPadResize.kt       # Pure drag-from-top resize maths for key/digit/letter sizes
    ├── DialPadLayout.kt       # Compact phone popup width & 3-column key-fit metrics
    ├── AnswerGestureResolve.kt # Shared call-pick gesture resolver for the in-call screen and previews
    ├── ContactSections.kt     # A–Z contact grouping with '#' last (JVM tested)
    ├── RecordingNaming.kt     # Sanitised recording file names, label parsing + number/contact matching (JVM tested)
    └── NoteReminders.kt       # AlarmManager reminders, notification receiver, boot re-arm
```

---

## Permissions

| Permission | Why it is needed |
| --- | --- |
| `READ_CONTACTS` | Show contact names, numbers and photos; resolve caller names; match groups, profiles and statuses. |
| `READ_CALL_LOG` | Show the Recents tab and per-contact history. |
| `WRITE_CALL_LOG` | Move deleted calls to Recently deleted and restore them. Deprecated on Android 10+ where the default dialer role grants call log write access instead (only requested on Android 9 and older). |
| `CALL_PHONE` | Place calls directly from the dial pad / Recents / Contacts / Favourites. Without it, OpenDial falls back to the system dialer. |
| `READ_PHONE_STATE` | Read the voicemail number and phone state for call handling. |
| `ANSWER_PHONE_CALLS` | Answer calls from the in-call UI and notification. |
| `POST_NOTIFICATIONS` | Ongoing-call, incoming-call, auto-redial cancel and note reminder notifications (Android 13+). |
| `USE_FULL_SCREEN_INTENT` | Wake the in-call screen for incoming calls while locked (ringing notification only; the ongoing-call notification deliberately has no full-screen intent). |
| `FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_PHONE_CALL` | Keep the ongoing-call notification tied to `OpenDialInCallService` (`android:foregroundServiceType="phoneCall"`) while a call is active so the Android 12+ `CallStyle` card stays in the notification panel instead of popping up as a heads-up overlay. |
| `MANAGE_OWN_CALLS` | Declared for the `phoneCall` foreground-service type (Android 14+ call-app requirement). |
| `RECORD_AUDIO` | Optional: requested at runtime only when you tap **Record** during an active call. Microphone audio is saved locally as `.m4a` in the app's private storage; no storage permission is used and nothing leaves the phone. |
| `VIBRATE` | Vibrate for call waiting, incoming calls and on answer. |
| `RECEIVE_BOOT_COMPLETED` | Re-arm pending note reminder alarms after a reboot. |

Special roles (not manifest permissions): **Default dialer** (Phone app role) for the full in-call screen, blocking and call log editing, and **Call screening** role (Android 10+) for blocked numbers and profile reject rules.

OpenDial **never** requests `INTERNET`, `ACCESS_NETWORK_STATE`, `ACCESS_FINE_LOCATION`, `READ_SMS`, `CAMERA` or account permissions. `RECORD_AUDIO` is optional and requested at runtime only when you tap **Record** during an active call.

---

## Backup format

Exports are plain UTF-8 JSON written wherever you choose via the system file picker (schema v2):

```json
{
  "app": "OpenDial",
  "schema": 2,
  "exportedAt": 1766000000000,
  "themeMode": "system",
  "favourites": [{ "contactId": 12, "name": "Asha", "number": "+91 98765 43210" }],
  "speedDial": { "2": "+91 98765 43210" },
  "notes": [{ "number": "+91 98765 43210", "name": "Asha", "text": "Call about order", "createdAt": 1766000000000, "reminderAt": 0 }],
  "background": { "type": "gradient", "wallpaperId": "rose" },
  "customization": {
    "settings": { "answerStyle": "two_button", "appIcon": "default", "autoRedial": false, "blurRadius": 8, "tintPercent": 35 },
    "contacts": [{ "number": "9876543210", "statusEmoji": "🎉", "statusText": "Busy at work", "groupId": "family" }],
    "groups": [{ "id": "family", "name": "Family", "numbers": ["9876543210"] }],
    "profiles": [{ "id": "night", "name": "Night", "startHour": 22, "endHour": 7, "action": "reject_unknown" }],
    "blockedNumbers": ["18001234567"]
  },
  "recentlyDeleted": [{ "number": "+91 98765 43210", "date": 1766000000000, "duration": 42, "type": 3, "deletedAt": 1766000100000 }]
}
```

- Restoring **validates the whole file first**, then replaces favourites, speed-dial keys, notes, theme, background, customization (statuses, groups, profiles, blocked numbers, app settings) and recently deleted calls. Invalid files abort without touching your data.
- UI preferences (theme, accent palette, dial pad tone, operator name and wired switches) are saved in the export as `uiPrefs`; the dial pad dimensions/shape/style live in `customization.settings`.
- Only the default photo background up to 4 MB is embedded (`imageBase64`). Built-in gradients are restored by their `wallpaperId`. Video backgrounds, custom ringtones, video ringtones and contact/group/profile image-video files are stored on the phone only and are not embedded, so on another phone those fall back to defaults.
- The importer accepts schema 1 (v1.0.0) and schema 2 files and rejects anything else.

---

## Known limitations (v2.1.30-beta.4)

- **The call page closes automatically when the call ends (by default).** The optional beta **Call-ended summary** switch in After Call Options is off by default: once Telecom reports the call as ended, the full-screen call page finishes and you return to the dialer/Home. When switched on, the summary card shows the caller, duration (or "Not connected"), recording status and Call back / Add note / Done (plus Save number for unsaved numbers) until you tap Done or Back. Use Recents to call the number again.
- **Beta features depend on device behaviour.** The incoming caller card's SIM/account pill comes from Telecom `PhoneAccount` and stays hidden when the device/ROM does not report a label. Press haptics follow the system touch-feedback setting (and can be unavailable on some ROMs). **Slider** is drag-only inside the bar (no tap-to-answer) and **Glide** only answers by sliding right (use its Decline action below the bar); an explicit Call pick gesture such as Swipe up / Swipe right replaces both layouts like any other style, but tapping any style in Answering style resets Call pick gesture to Match answering style (re-apply the gesture from Call pick gesture to override again). **Glow light** uses dark rings over the call background with a white answer button and a red Decline pill. **Swipe up / Simple you** uses the minimal white knob + italic hints layout; **Banner** shows its own Message / Urgent? chips instead of the generic top row. The silenced pill only appears when Flip to silence (Settings) actually triggers while ringing, and silencing still does not reject the call. Beta installs share the same package and debug key as stable, so installing replaces the stable app on the phone.
- **Outgoing calls use a foreground Calling… placeholder.** When you dial from OpenDial as the default Phone app with `CALL_PHONE` granted, OpenDial places the call directly through Android Telecom (`TelecomManager.placeCall`) and opens the call page immediately with a Calling… placeholder; it switches to live Telecom state as soon as `InCallService` reports the call. If Telecom never reports it (for example no SIM or network rejection), a "Could not place call" message appears and the placeholder closes after 8 seconds. Pressing Back on the placeholder cancels the pending call. When OpenDial is not the default dialer, calls fall back to the system call flow as before; the **Show full-screen call screen** switch still controls automatic full-screen opening for incoming calls.
- **Notification shortcuts depend on the system notification UI.** Incoming ringing calls (all Android versions) now use OpenDial's own polished liquid-glass RemoteViews card (halo-ringed blue gradient avatar with caller initial, caller name, green-dot "Incoming call" line with SIM label when reported; compact view with circular red/green buttons, expanded view with "INCOMING CALL" overline, ring-pulse artwork and full-width Decline / Answer pills) with the call-screen full-screen intent (wakes the call page while locked) on the high-importance call channel. Ongoing calls on Android 12+ (API 31+) use the platform `CallStyle` template, posted by v2.1.25 through `startForeground()` on `OpenDialInCallService` (`foregroundServiceType="phoneCall"`) on its own default-importance **Ongoing call** channel and with **no full-screen intent** — the foreground service satisfies Android 12+'s `CallStyle` rule ("foreground service or full-screen intent"; without either `NotificationManagerService` throws `IllegalArgumentException`, which caused the v2.1.15–v2.1.16 crash), and the missing full-screen intent keeps the card in the notification panel instead of a floating heads-up overlay. The ongoing card shows the caller header, an optional call-duration chronometer and **Speaker · Mute / Unmute · Hang up** pill buttons (app name/avatar/duration formatting is drawn by the system/OEM skin). If an OEM/Android background policy blocks the foreground start or the platform rejects `CallStyle`, OpenDial posts its own RemoteViews pill card through `NotificationManagerCompat` (also on the quiet channel and without a full-screen intent); Android 7–11 uses that RemoteViews card. Some OEM skins may restyle custom notification views. Notification buttons need the Android 13+ notification permission.
- **Call recording is microphone-based and best effort.** Android blocks third-party apps from the cellular call audio stream (`VOICE_CALL` / `VOICE_DOWNLINK` are privileged permissions), so OpenDial records from the microphone with `MediaRecorder` (AAC in MPEG-4 `.m4a`). Keep **Speaker** on for the best chance of capturing both sides; Android's concurrent-capture rules may silence an ordinary app's microphone during an active cellular call on some phones/OEM ROMs, so you may hear only your own side, the remote side may be quiet, or the microphone may be refused/busy while a cellular call is active. Recording starts only from **More → Record** during an active call (the microphone permission is requested the first time), shows a red **Recording · mm:ss** indicator, stops automatically when the call ends or the in-call service is destroyed, and saves files in OpenDial's app-specific `Recordings` folder (listed, played and deleted from **Recordings** in the drawer, and per number from **History**, where a recording whose save time falls inside a call's time window — call start to start + duration, with a 2-minute tolerance — appears directly under that call's card; recordings with no matching call stay under **Recordings** at the bottom). Per-number matching uses the saved label — the recording's number (last 10 digits, any formatting) or the saved contact name (punctuation/spacing-insensitive); recordings made under a different name before a contact was renamed or saved may not appear under the new name, two contacts sharing a name can both list the same name-matched recordings, and a recording stopped manually mid-call or attached to a call log entry whose duration/timestamp differs by more than the 2-minute tolerance falls back to the bottom **Recordings** section. Recordings are not in backups, are removed when you uninstall OpenDial, and never leave the device — no storage permission or `INTERNET` permission is used.
- **No on-device runtime testing yet.** This release was verified by successful debug + release builds, JVM unit tests, manifest/APK permission inspection, APK signature verification, repository guards, CI runs and an AOSP `NotificationManagerService` source check (Android 12–14) for the `CallStyle` rule behind the v2.1.17 fix; real call-flow testing across Android versions and OEM ROMs (including the v2.1.30-beta.4 polished liquid-glass incoming-call notification card in the notification panel (expanded + collapsed layouts, avatar halo, ring-pulse artwork, SIM subtitle, Decline/Answer actions, full-screen intent), the v2.1.30-beta.2 reference-image pickup layouts — Slider, Glow light, Glide, Swipe up / Simple you and Banner — and their animated live previews, the v2.1.30-beta.2 Answering style selection resetting an explicit Call pick gesture override, the v2.1.30-beta.1 Liquid Glass style, upgraded caller card with SIM/account and status pills plus ripple ring, pulsing ongoing-call timer, press ripples and haptics, swipe-down close for the More row, Flip-to-silence feedback pill and the optional call-ended summary card, the v2.1.29 liquid-glass pickup controls, animated press feedback, bobbing glowing gesture knob and hint emphasis on the real incoming call screen and in the settings preview, the v2.1.28 animated live previews in Personalize / Answering style / Call pick gesture, the v2.1.27 Recents-style History call cards and inline recordings under each call, the removed call-page minimize button, the v2.1.26 Recents Profile · Message · History quick actions and per-number History call history + recordings list, the v2.1.25 ongoing-call notification staying in the panel instead of a floating heads-up overlay, Contacts A–Z + `#` ordering, Record/Stop capture quality and the Recordings screen, the outgoing-call page opening, bottom More controls, ongoing-notification Speaker / Mute / Hang up shortcuts, incoming call-style notification, compact Material popup Dial Pad (Dock + Classic), tap-outside dismiss, bottom Customize sheet, vertical position control, Mini–XL presets, 28 dp minimum keys, digit fonts, visibility switches, key styles/shape on both looks, in-call keypad presets, blue default theme, redesigned call screen, keypad sheet, pick gestures, dial pad customization, background presets and refreshed home/settings surfaces) is still pending. Bug reports with device/Android version are very welcome.
- **Dial Pad is a compact fixed popup over Home.** Home keeps its top bar, Recents / Contacts list and bottom navigation behind a dimmed scrim (about 32 % black); Home rows are non-interactive while the popup is open. Tapping the dimmed area outside the card closes the popup instead of touching Home (as does Back). Both Dock and Classic cards are opaque and width-capped (276/292–360 dp), so Home stays visible around them; the popup never moves when dragged — only the top handle resizes the keys — and very tall pads scroll inside the card.
- **Top-edge resize changes size, not the layout preset.** Dragging the top handle updates key size (28–92 dp) and scales digit/letter sizes proportionally inside 12–40 sp / 6–18 sp; if a drag hits the minimum or maximum the inline pill stops at 28 dp or 92 dp. The handle consumes vertical drags on the top ~30 dp of the popup card (Dock panel or Classic card); dragging anywhere else on the pad does nothing, so the popup stays fixed. During the drag only local overrides change; settings are saved once when you release.
- **Live previews are miniature illustrations.** They are drawn with sample content (caller "Mom", sample time 0:42, sample call rows) rather than live call-log or contact data, and buttons inside previews are visual only. The incoming-call preview's gesture knob, caller ring and Glow light / Aura halos animate as an automatic demo loop (the gesture knob is not draggable in the preview); the actual incoming call screen uses the same liquid-glass styling and animation timings plus the draggable gesture control, idle bob, drag glow and hint emphasis. Press scale/tint animations play only on the real call screen's buttons. The Customize call screen preview shows your real background with real blur/tint (blur is only visible for image/video backgrounds, as noted below); the Dial pad preview is auto-scaled to fit and reflects in-progress slider values. Preview cards sit pinned under the top bar on most screens, so the option list scrolls beneath them.
- **Vertical position places the popup statically.** The 0–100 % slider/presets split the free space between the system bars (it is not an absolute pixel offset): 0 % keeps the popup near the top, 100 % at the bottom (default), and 50 % is roughly the middle. The position can only be changed from Dial pad settings or the Customize sheet — there is no drag-to-move gesture. If the popup is taller than the available height it caps and scrolls inside its card; in Classic the Customize · Call · Contacts bar stays pinned at the bottom of the card. Reducing top/bottom key padding or switching off the number row/suggestion row gives the position control more room to travel. The in-call keypad is unaffected (it is a bottom sheet).
- **Dock and Classic are two layouts, not two feature sets.** Both share background presets, key shape, corner roundness, key style (Borderless / Tonal / Elevated / Outline / Glass), size, spacing, padding, digit font and feedback switches. Dock differs by keeping its top shortcut row, notched circular call button, red backspace and compact number row; Classic shows the full grid, number card, suggestion row and bottom Customize · Call · Contacts bar. Background presets recolor both panels (Default is near-black in dark mode and white/blue-white in light mode; fixed presets use their own palette).
- **Settings search is local and literal.** It matches words against each entry's title, subtitle, section and keyword list (case-insensitive, all words required); it does not use fuzzy spelling or search inside sub-screens other than the Dial pad deep links. Dial pad sub-setting results open the Dial pad screen scrolled to the matching group with a brief highlight.
- **Customize sheet preview is auto-scaled.** It fits the sheet width without scrolling and shows the exact chosen proportions; very large pads are shown at a smaller percentage so all three columns stay visible. Close the sheet to see the pad at full size. Both looks now show their own compact card preview and expose shape, corner and key style controls.
- **CodeRabbit needs a one-time GitHub App install.** The configuration file is in the repo, but automated CodeRabbit reviews start only after the repository owner installs the CodeRabbit GitHub App from https://github.com/apps/coderabbitai. The repo-guard checks and the Android Lint report workflow run in GitHub Actions without any extra setup.
- **Lint report is informational.** Android Lint runs with `continue-on-error` and uploads its report as an artifact; it does not block builds yet.
- **Preset matching is exact.** Size presets stay highlighted only while every size value matches the preset exactly; moving any slider clears the highlight.
- **Fixed background presets override the system theme on the Dial Pad and in-call keypad only.** Choosing White/Sky/Azure/Mint/Lavender/Warm/Accent/Midnight always uses that pad palette (with readable text) regardless of light/dark mode; all other screens follow the app theme. The in-call keypad now uses the same background preset, shape, key style, spacing, letters and digit font, with key size capped at 52–64 dp so the sheet fits comfortably.
- **No country/dial-code row.** The Dial Pad deliberately omits the country picker and dial-code banner; type an international prefix manually (`+` via long-press `0`).
- **Auto-shrink safeguard & compact popup cap.** The popup width is built from the 3-column key grid plus a small margin, with a 276 dp minimum for Dock, 292 dp for Classic and a 360 dp maximum, so it stays a floating phone popup even on tablets or in landscape. If a very large key size combined with wide side/column spacing would overflow the card width (or a small screen), keys are drawn slightly smaller than the chosen size so all three columns stay visible; the settings preview and the `Size N dp` pill show the selected size and the grid adapts to fit.
- **In-call keypad is compact by design.** It follows your background preset, shape, corner, key style, spacing, letters, digit font and haptic preference, but caps key size (52–64 dp), digit size (18–30 sp), letter size (8–16 sp), row gap (4–12 dp) and column gap (4–14 dp) so the keypad sheet fits comfortably on screen.
- **No call-page minimize button (v2.1.27).** The top-left chevron/minimize button was removed from the call page. To leave the call page, use the system Home or Recents button; the call keeps running through the bound `InCallService` with its ongoing notification in the notification panel (including the Speaker · Mute / Unmute · Hang up shortcuts). Behaviour of the return-to-call notification depends on your OEM's battery policy.
- **More lives at the bottom of the call page.** The main row has four glass pills (Mute · Keypad · Speaker · More); tapping More turns it into Less and expands Hold / Resume, Add call, Note (when enabled), Record / Stop, Swap and Merge (when available) above the row (the row scrolls sideways if every control does not fit). There is no longer a top-right three-dot button.
- **Design is reference-inspired, not a pixel-exact clone.** It follows the clean blue-white dial pad, blue gradient call screen, ringed photo, glass pills and keypad sheet layout using OpenDial's own colors, icons and offline wording; commercial rate banners, online features and proprietary assets are intentionally not reproduced.
- **Still preference-only / informational:** Callback SIM check is saved as a preference but does not change call behaviour yet; Call Bubble and Quick responses show an explanation instead of a toggle.
- **Sensor-based features depend on hardware and OEM battery policies:** Flip to silence uses the accelerometer while ringing (silences the ringtone and vibration, it does not reject the call); Disable proximity sensor uses a proximity wake lock during earpiece calls; Flash alerts pulses a white screen overlay (not the camera LED flash); Contact image as background only applies when no custom background is assigned and the contact has a photo.
- Default SIM Card opens the system SIM settings; in-app per-call SIM selection is not implemented.
- Tags, user avatars, social links and online cloud features from commercial dialers are intentionally absent (offline equivalents only).
- No SIP/VoIP accounts, video calling or manual dual-SIM picker (the system default SIM is used). Call recording is microphone-based and best effort (see above).
- Image/video/ringtone media files are stored on the phone only and are not embedded in backups (built-in gradients are).
- Blur is applied with Compose `Modifier.blur` / RenderEffect and is only effective on Android 12+; older versions show the background without blur.
- Calling a number from a SIM-less device or without the `CALL_PHONE` permission falls back to the system dialer.
- Call waiting, add-call, merge and swap depend on the device's Telecom/dual-SIM support; a waiting call's answer/decline controls appear on the in-call screen while the other call is held/active.
- Auto-redial state is in memory: rebooting or force-stopping OpenDial cancels pending retries.
- UI strings are English-only for now; no localization files yet.
- **JVM unit tests cover pure logic only.** Number normalisation, settings normalisation/serialisation, profile/contact parsing, backup document build/parse, Settings search matching, dial pad resize + compact layout maths, call-pick gesture resolution (including the settings preview's swipe-demo directions), Recents swipe gesture resolution (right = call, left = delete), Recents card copy and avatar-gradient rules ("Outgoing call" / "Incoming call" labels, digit → blue / letter → pink), Contacts A–Z + `#` last grouping (accented letters, numbers, symbols and non-Latin names), recording file-name sanitisation, label parsing, number/contact matching for per-number History and recording-to-call time-window assignment for inline placement under call cards, call-notification copy/action/style rules (including the ongoing-notification Speaker · Mute · Hang up button order, labels and icons) and outgoing-call routing (Telecom vs ACTION_CALL vs ACTION_DIAL) are covered by `./gradlew testDebugUnitTest` (86 tests in 11 files, also run in CI), together with the beta v2.1.30-beta.1 answering-style IDs/labels (`liquid_glass`, `slider`, Glide's dedicated slide layout and Slider label), the beta v2.1.30-beta.2 style-pick reset (`STYLE_PICK_GESTURE` so every reference-image style resolves to its own layout when a style is tapped), the beta v2.1.30-beta.3/beta.4 ringing-notification copy (`callerInitial`, `ringingSubtitle` + SIM label) + RemoteViews-allowed widget check for all four call notification layouts, and `callEndedSummary` normalisation, serialisation and default-off parsing. Compose UI, SQLite repositories, ContentResolver/SAF file I/O, background image base64 decoding, actual customization persistence and Telecom call flows have no automated or instrumented tests yet and still need manual on-device checking.

---

## Roadmap

- [x] In-call DTMF keypad, hold, mute, speaker, add call, merge, swap
- [x] Per-contact / group / profile backgrounds, ringtones and video ringtones
- [x] Call status, call profiles, blocked numbers, auto redial, speed dial
- [x] Notes with reminders, recently deleted call log, automatic call-page close after a call
- [x] 12 app icons, 12 built-in gradients
- [x] 12 answering styles (stable v2.1.29) + 2 beta styles — Liquid Glass & Slider (v2.1.30-beta.1/beta.2)
- [x] Beta v2.1.30-beta.1: caller card hero, pulsing timer, haptic + ripple polish, swipe-down More row, silenced pill, optional call-ended summary
- [x] Beta v2.1.30-beta.2: tapping an Answering style resets Call pick gesture override to Match answering style so the style layout + live preview update
- [x] Beta v2.1.30-beta.3: OpenDial liquid-glass incoming-call notification card (avatar initial, single "Incoming call" line, Decline/Answer pills + compact circular buttons)
- [x] Beta v2.1.30-beta.4: richer notification card design only — halo avatar, green-dot Incoming call + SIM subtitle, INCOMING CALL overline, ring-pulse artwork, glossy pills/circles
- [x] Backup schema v2 (v1 compatible)
- [x] JVM unit tests for number normalisation, settings normalisation/serialisation and backup build/parse
- [ ] On-device testing and screenshots
- [ ] Dual-SIM selection dialog
- [ ] Localization (starting with Hindi)
- [ ] Instrumented (on-device) UI tests
- [ ] F-Droid-ready reproducible release instructions

---

## Contributing

Issues and pull requests are welcome — see [CONTRIBUTING.md](CONTRIBUTING.md). Please keep OpenDial 100 % offline: PRs that add `INTERNET`, ads, analytics, tracking SDKs or copied proprietary assets will not be accepted.

## Privacy

See [PRIVACY.md](PRIVACY.md).

## License

OpenDial is free software: you can redistribute it and/or modify it under the terms of the **GNU General Public License v3.0** as published by the Free Software Foundation. See [LICENSE](LICENSE) for the full text.

OpenDial is distributed in the hope that it will be useful, but **WITHOUT ANY WARRANTY**; without even the implied warranty of MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.

Bundled third-party components (Material Symbols icons, Inter font) remain under their own licenses — see [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md) and the `licenses/` folder.
