![Chainline — Daily goals. Longer streaks. Higher ranks.](docs/banner.svg)

<p align="center">
  <strong>One day. One more link.</strong><br>
  Android 12+ &nbsp; · &nbsp; Native Kotlin &nbsp; · &nbsp; Offline tracking
</p>

<p align="center">
  <a href="https://github.com/jpm5109/Chainline/releases/latest"><strong>Download Chainline</strong></a>
  &nbsp; · &nbsp; <a href="CHANGELOG.md">What's new</a>
  &nbsp; · &nbsp; <a href="PRIVACY.md">Privacy</a>
  &nbsp; · &nbsp; <a href="SECURITY.md">Security</a>
</p>

## Build a streak for each goal

Chainline is a daily habit tracker that turns consecutive check-ins into ranks. Read for 20 minutes, practice guitar, or take an evening walk. Each goal has its own streak, so missing a walk won’t interrupt your reading streak.

The dashboard shows how many goals you’ve finished today. Select a goal to see your last seven days, your current rank, and how many more days you need for the next one.

## Get started

1. **Install the app.** Follow the APK link in the [latest release notes](https://github.com/jpm5109/Chainline/releases/latest). The APK uses a development certificate. [Verify the checksum and signer](SECURITY.md) before opening it.
2. **Add a goal.** Tap **Add your first goal** and give it a name you’ll recognize in a reminder.
3. **Check in.** When you finish, tap **Check in for today**. A flame animation celebrates the check-in, and the button changes to **Done for today**.
4. **Come back tomorrow.** Tap a row under **Daily goals** to switch goals. Each one counts a maximum of one check-in per local calendar day.

> [!IMPORTANT]
> To keep your progress, install updates over the existing app with the same signing certificate. Uninstalling or clearing app storage erases all goals and check-ins. Save and verify an encrypted backup before uninstalling. Versions through 1.8 have no recovery service.

## How ranks work

Your streak stays active through the end of the day after your last check-in. For example, if you check in on Monday, you have until the end of Tuesday to continue. Miss all of Tuesday and that goal returns to Rookie on Wednesday. Your previous check-ins stay in its history.

| Rank | Consecutive days |
| --- | ---: |
| Rookie | 0 |
| Bronze | 1–2 |
| Silver | 3–6 |
| Gold | 7–13 |
| Platinum | 14–29 |
| Diamond | 30–59 |
| Master | 60–99 |
| Champion | 100–364 |
| Legend | 365+ |

## Reminders and privacy

Open **Menu → Reminders** or tap the schedule below your goals. Tap a time, choose the hour and minute, then select **Save schedule**. Chainline sorts the three times and displays them using your phone’s clock format. To return to **8 AM, 2 PM and 8 PM**, select **Reset to defaults** and save.

- **Daily limit.** Chainline sends up to three reminders across all goals, only while goals remain unfinished. Editing a reminder after it has fired won’t repeat it that day.
- **Delivery.** On Android 13 or later, allow notifications when prompted. Chainline schedules each reminder in local time with a wakeup alarm and a backup job. No special alarm access is required. Android may delay or skip delivery to conserve battery. Swiping away the app normally leaves reminders scheduled, but some phones restrict background launches. If reminders only appear when you reopen the app, check whether your phone allows background activity for Chainline. After a force stop, reopen the app.
- **Keep goals private.** Chainline stores names and check-in dates on your phone. Daily tracking needs no account. This offline build requests no Internet permission. Reminders can show goal names on your lock screen.
- **Remove a goal.** Tap the trash icon beside it and confirm **Delete goal**. This permanently deletes that goal’s history and leaves your other goals intact.

See the [privacy policy](PRIVACY.md) for details about storage, permissions, and deletion.

## Profile and backups

Open the menu to edit your profile, choose a photo or avatar, report an issue, or view About.

1. Choose **Encrypted backup & restore → Create backup file**.
2. Enter a unique passphrase of at least 12 characters twice. Save it separately. A lost passphrase cannot be reset.
3. Save the `.chainline` file in **Documents** on your phone. Wait for the saved and verified message before uninstalling.
4. After reinstalling, choose **Restore from file**, unlock the file and review the goal count. Confirm only if you want to replace your current goals and profile.

Make a new file after changes. Keep a second copy elsewhere in case you lose your phone.


## Build and test

On Linux x86-64, install Java 21, Bash, curl, zip, unzip, and GNU coreutils. Review the [Android SDK license](https://developer.android.com/studio/terms) before using the SDK tools.

```sh
git clone https://github.com/jpm5109/Chainline.git
cd Chainline
bash setup.sh
bash build.sh
```

The [setup script](setup.sh) verifies downloads and installs Kotlin 2.0.21, Android Platform 35, and Build Tools 35.0.0 under `.tools/`. The [build script](build.sh) runs the [automated checks](tests/Test.kt), packages the app, and verifies the signature on `build/Chainline.apk`.

Keep `.tools/debug.jks` private and reuse it for local updates. A fresh local key differs from the published APK’s key. Use a separate test device or emulator if you already have the published app installed.

<details>
<summary><strong>Run a device smoke test</strong></summary>

With Android Platform Tools installed and a test device connected, run

```sh
adb install -r build/Chainline.apk
adb shell am start -n dev.chainline/.MainActivity
```

- Add two goals. Check in on one and confirm it reaches Bronze while the other stays at Rookie.
- Reopen the app and confirm both goals retain their progress.
- Tap a reminder to open an unfinished goal. Complete all goals and check that later reminders stay silent.
- Cancel a deletion, then confirm it. Verify that the other goal keeps its history.

</details>

## Feedback and security

[Report a bug or suggest a feature](https://github.com/jpm5109/Chainline/issues). For bugs, include your Android version, Chainline version, and steps to reproduce. Remove personal goal names from screenshots. For vulnerabilities, follow the [security reporting guide](SECURITY.md).

---

Created by [@jpm5109](https://github.com/jpm5109) · [Release history](CHANGELOG.md) · [Third-party notices](THIRD_PARTY.md)
