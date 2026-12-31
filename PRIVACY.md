# Privacy and data handling • Chainline 1.11.1

## Device storage

Daily tracking works offline. Chainline stores check-in dates, goals, selection, reminder settings and profile in an app-private AES-256-GCM encrypted file. Android Keystore holds the local key. The first launch imports the old goal preferences and checks the encrypted copy before clearing those preferences. No secure erasure of old media or system snapshots is guaranteed.

Unlocking the phone gives access to the local profile. The app has no analytics or advertising SDK. The Android document picker grants access to a photo you select. A resized JPEG copy is stored with your profile. Choosing an avatar replaces that copy when saved.

## Local backups

Backup files are manual snapshots encrypted on the phone with AES-256-GCM. A separate passphrase derives the key using PBKDF2-HMAC-SHA256 with 600,000 iterations and a fresh random 16-byte salt. The app does not save or upload the passphrase. Losing it prevents recovery. Backup contents include goals, check-in dates, the selected goal, profile, photo and avatar. Session credentials, reminder settings and connection settings are excluded.

This build has no Internet permission. The system file picker may offer third-party storage providers. Choose local Documents for offline storage.

## Notifications and external links

Android 13+ asks for notification permission. Chainline uses Android’s inexact alarms and scheduled jobs without special alarm access. Custom reminder times stay in encrypted local storage and are excluded from exported backups. Boot access reschedules reminders. Scheduled and posted reminder slots stay on the device. Goal names can appear on the lock screen, in notification history or on connected devices. Disable notifications or hide previews for privacy.

Creator links and feedback drafts open externally on GitHub. Chainline supplies a generic template without your goals or profile. GitHub issues are public. Review text and screenshots before posting and use private reporting for security issues.

## Deletion

Delete a goal with the trash icon. Clearing storage or uninstalling removes local data and the device key. Automatic Android backup is disabled. Exported files remain until separately removed.
