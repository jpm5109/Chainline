# Privacy and data handling

Chainline runs offline. The app has no Internet permission, account, advertising, analytics, remote crash reporting or developer-operated server. It sends no goal data to the developer or third parties.

The **Created by @jpm5109** link opens the creator’s public profile in an external browser or GitHub app. Chainline passes only the profile URL. GitHub’s privacy policy applies when you open the link.

## On this phone

The app stores goal names, all check-in dates and the selected goal in private Android SharedPreferences. Dates use the local calendar. The seven-day display does not limit storage to seven days. Streaks are calculated on the device. Android isolates the files from ordinary apps. Chainline adds no separate encryption or PIN.

## Notifications

Ranks are calculated locally. The app also stores whether it requested notification permission and the last reminder slot sent. POST_NOTIFICATIONS allows reminders on Android 13 and later. RECEIVE_BOOT_COMPLETED lets Android restore scheduling after restart. You can decline notifications and still track goals.

A reminder can show a goal name and unfinished goal count on the lock screen or connected devices. Hide notification content or disable Chainline notifications in Android settings to limit visibility. Android notification history may retain past alerts.

## Retention and removal

Use the trash icon beside a goal and confirm deletion to remove its name and check-ins. Recreating the goal starts a new streak. Other goals remain intact. Reminder preferences and the last reminder slot stay on the phone. To erase the local data, open Android Settings → Apps → Chainline → Storage → Clear storage. This removes every goal and cannot be undone. The app has no export or recovery service. Android backup is disabled in the manifest. Device manufacturers may still allow device-to-device transfer.

Avoid sensitive goal names. Your keyboard, screenshots and device settings can affect what others see.
