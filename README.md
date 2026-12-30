![Chainline — Daily goals. Longer streaks. Higher ranks.](docs/banner.svg)

# Chainline

[Download v1.3](https://github.com/jpm5109/Chainline/releases/tag/v1.3) · [Changes](CHANGELOG.md) · [Privacy](PRIVACY.md) · [Security](SECURITY.md) · [Third-party notices](THIRD_PARTY.md)

**Development-signed APK** · Android 12+ · Kotlin · Offline

Verify the APK using the security guide before opening it on your phone. If Android asks, allow installation from your download app temporarily and revoke that permission afterward. Install over a matching earlier build to keep your goals. Clearing storage or uninstalling erases progress.

A native Kotlin daily goal tracker for Android 12 and later. Choose a goal, then tap **Check in for today** once you finish it. Tap a row under Daily goals to switch goals. Each goal has a separate streak and a rolling seven-day history.

Tap **Add goal** to create a goal. Each row shows its rank and streak. Tap the trash icon on a row and confirm **Delete goal** to permanently remove that goal and its history. Cancel keeps everything. Removing the last goal stops scheduled reminders until you add another.

The phone's local calendar determines the day. Yesterday's streak stays active until today ends. Missing an entire day resets the current streak. Records live in the app's private storage and are lost on uninstall or clearing app data.

## Build on Linux x86-64

Use Java 21, Bash, curl, zip, unzip and GNU coreutils. Review the Android SDK license before using its tools. From the repository root run

```sh
bash setup.sh
bash build.sh
```

Setup checks the downloads and extracts Kotlin 2.0.21, Android platform 35 and build tools 35.0.0 into .tools. The build runs the streak tests, compiles Kotlin, packages resources, converts bytecode to DEX and signs build/Chainline.apk with a local development key. Keep .tools/debug.jks to install updates over your previous builds. This key is for debugging only.

## Device smoke test

Transfer build/Chainline.apk to a test phone and open it, or use Android platform tools with a connected device.

```sh
adb install -r build/Chainline.apk
adb shell am start -n dev.chainline/.MainActivity
```

Add a goal and check in. Look for a flame burst, a count of one and a disabled completion button. Add a second goal and verify it starts at zero. Reopen the app and select the first goal to verify persistence.

## Ranks and reminders

Each goal earns its own rank from its current streak. Rookie starts at zero, Bronze at 1 day, Silver at 3, Gold at 7, Platinum at 14, Diamond at 30, Master at 60, Champion at 100 and Legend at 365. A missed full day returns the goal to Rookie. Earlier check-ins remain in its history.

Allow notifications when prompted on Android 13 or later. Tap the reminder times below the goals to open Android notification settings. Chainline schedules local reminders around 8 AM, 2 PM and 8 PM. Android power management may delay or skip delivery. Each time slot is shared across all goals. Check in on all goals to silence the remaining reminders for the day.

For a device check, leave two goals unfinished before a reminder. Verify a single notification opens a pending goal. Complete both goals and check that later reminders stay silent. Reboot and confirm reminders resume the following day.
