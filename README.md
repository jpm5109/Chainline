# Chainline

[Download v1.0](https://github.com/jpm5109/Chainline/releases/tag/v1.0) · [Changes](CHANGELOG.md) · [Privacy](PRIVACY.md) · [Security](SECURITY.md) · [Third-party notices](THIRD_PARTY.md)

**Development preview** · Android 8.0+ · Kotlin · Offline

Verify the APK using the security guide before opening it on your phone. If Android asks, allow installation from your download app temporarily and revoke that permission afterward. Install over a matching earlier build to keep your goals. Clearing storage or uninstalling erases progress.

A native Kotlin daily goal tracker for Android 8.0 and later. Choose a goal, then tap **Check in for today** once you finish it. Tap a row under Daily goals to switch goals. Each goal has a separate streak and a rolling seven-day history.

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
