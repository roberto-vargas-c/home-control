# Home Control

Your own Android app for Philips Hue, Tapo and Govee, with schedules like "morning lights".
No Alexa and no vendor cloud: the phone talks to each device directly on your home Wi-Fi,
and all settings stay on the phone.

## What it does
- **Home tab:** a sky card that follows the time of day, with a glowing orb that brightens as more lights
  come on, plus "Light it up" and "Lights out". Every light and plug is a tile: tap to switch it,
  slide sideways to dim (the lit part of the tile is the brightness), hold to rename. Pull down to refresh.
- **Automations tab:** time-based rules (time, days of the week, which devices, on/off, brightness),
  each shown with its time of day, lit day dots and when it runs next ("in 3 h 10 min").
  Templates for "Rise and shine", "Golden hour" and "Lights out", "Run now" to test, and "Duplicate".
- **Setup tab:** connect each brand, and the two Android permissions that make schedules reliable.
- **Quick Settings tile:** "All lights off" from the notification shade.

## Build and install
Pick one:
1. **Android Studio (Windows/Mac):** File > Open > this folder, wait for sync, then Run with your
   phone plugged in (USB debugging on), or Build > Build APK(s).
2. **GitHub:** push this folder to a GitHub repo. The included workflow builds the APK;
   download it from the repo's Actions tab > latest run > "HomeControl-apk".

To install a downloaded APK, open it on the phone and allow "Install unknown apps" when asked.

### Signing
Updates only install over each other when they're signed with the same key. The workflow signs with the
permanent release key when the repo has two Actions secrets: `SIGNING_KEYSTORE_BASE64` (the keystore file,
base64) and `SIGNING_KEY_PASSWORD`. Without them it falls back to a debug key and names the artifact
"HomeControl-apk-debug-signed". The keystore is never committed: keep a backup of it, because a lost key
means the next update has to be a fresh install.

## Connect your devices
- **Hue:** Setup > Find bridge (searches your Wi-Fi first, then Hue's online lookup) > press the round button on the bridge > Pair. Lights import automatically.
- **Tapo:** in the Tapo app turn on *Me > Third-Party Services > Third-Party Compatibility*.
  In Home Control enter your Tapo email/password, Save, then add each device by its IP
  (Tapo app > device > settings > Device info). Tip: give devices a fixed IP in your router.
- **Govee:** in Govee Home open each device > settings > turn on *LAN Control*, then Scan.
  Only Govee models with LAN Control are supported. Scan again after a router change: devices keep their names.

## Making schedules reliable
Phone-only means automations run on the phone, so:
- Allow **Alarms & reminders** (Setup shows a button if it's missing).
- Set battery usage for Home Control to **Unrestricted**.
- The phone must be on and on your home Wi-Fi at the scheduled time.

## Code map
- `devices/` – HueClient (local API v1), TapoClient (KLAP v2), GoveeClient (LAN UDP), DeviceController.
- `automation/` – Scheduler (exact alarms), AlarmReceiver (runs a rule, books the next), Runner.
- `data/` – models and on-phone storage.
- `ui/` – Jetpack Compose screens and theme.
- `tile/` – the Quick Settings tile.
- `app/src/test` – unit tests for the schedule maths (`./gradlew :app:testDebugUnitTest`).
