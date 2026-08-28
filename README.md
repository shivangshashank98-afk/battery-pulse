# BatteryPulse

A native Android battery-health app inspired by "Electron: battery health info" — shows
health %, mAh (design/estimated capacity), voltage, temperature, current, charging
status/type, technology, and presence, all read live from Android's `BatteryManager`
and the `ACTION_BATTERY_CHANGED` system broadcast.

## Why native (not a web app)

Health %, mAh, voltage, temperature, and current can only be read through Android's
native battery APIs — a browser/PWA has no access to them. This project is a real
Android Studio project (Kotlin + Jetpack Compose).

## Build it entirely from your phone (GitHub Codespaces)

You don't need Android Studio or a PC. Do this from any browser:

1. **Push this project to a new GitHub repo** (same way you did for Mala Counter —
   create a repo, upload these files via GitHub's web UI, or use `git push` if you
   have it).

2. **Open a Codespace** on that repo: on the repo page, tap **Code → Codespaces →
   Create codespace on main**. This spins up a full Linux dev environment in your
   browser — works fine on mobile.

3. **In the Codespace terminal**, run these commands once to set up the Android SDK
   and Gradle wrapper (Codespaces' default image doesn't ship these):

   ```bash
   # Install the Android command-line tools
   curl -o cmdline-tools.zip https://dl.google.com/android/repository/commandlinetools-linux-11076708_latest.zip
   unzip -q cmdline-tools.zip -d android-sdk/cmdline-tools
   mv android-sdk/cmdline-tools/cmdline-tools android-sdk/cmdline-tools/latest
   export ANDROID_HOME=$PWD/android-sdk
   export PATH=$PATH:$ANDROID_HOME/cmdline-tools/latest/bin

   # Accept licenses and install the platform + build tools this project targets
   yes | sdkmanager --licenses
   sdkmanager "platform-tools" "platforms;android-34" "build-tools;34.0.0"

   # Generate the Gradle wrapper (not included in this download)
   gradle wrapper --gradle-version 8.7
   ```

4. **Build the APK:**

   ```bash
   ./gradlew assembleDebug
   ```

   The finished file appears at `app/build/outputs/apk/debug/app-debug.apk`.

5. **Download the APK**: right-click it in the Codespaces file explorer → **Download**.
   Transfer to your phone (or open the Codespace in your phone's browser and download
   directly), then tap it to install (you'll need to allow "install unknown apps" for
   your browser/files app once).

## What's implemented

- Battery level %, charging status, and charge type (AC/USB/Wireless)
- Battery technology (e.g. Li-ion), temperature, voltage
- Instantaneous and average current draw (where the device supports it)
- Remaining charge counter (mAh)
- **Health % estimate**: design capacity is read via reflection on the internal
  `PowerProfile` class (the same technique every battery-health app on the Play
  Store uses, since Android has no public API for factory-rated capacity), then
  compared against a live-estimated full capacity derived from the charge counter
  and current level %. This is an estimate, not a certified reading — same caveat
  Electron and similar apps carry.

## Known limitations

- `PowerProfile` capacity lookup can fail silently on some OEM skins — the UI shows
  "unavailable" rather than a wrong number in that case.
- Current/average current properties aren't supported on every chipset; those rows
  show "N/A" when the OS returns no data.

## Next steps you may want

- Real launcher icon (currently uses a system placeholder icon)
- 7-day history chart (you've already built this pattern for Mala Counter — same
  idea, swap japa counts for battery % samples)
- Foreground service + notification for background monitoring
- Ads / in-app purchase for a "pro" tier, if you want to monetize like Electron does
