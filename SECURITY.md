# Security policy

The latest APK uses the same development certificate as earlier previews. Older tags are historical and have no separate patch stream. No independent security audit or full device test suite has been completed.

## Verify v1.11.1

Download the APK and SHA256SUMS from the [release](https://github.com/jpm5109/Chainline/releases/tag/v1.11.1). With Android Build Tools on PATH, run the following in the download folder.

```sh
sha256sum -c SHA256SUMS --ignore-missing
apksigner verify --verbose --print-certs Chainline-1.11.1.apk
```

Check that the APK itself reports OK and the signer certificate SHA-256 matches

```text
869e08d065625bb02b9c676300fa28331561492e60675e6f93c37c164fc4e79d
```

A checksum detects corruption. Verify the certificate against a trusted prior copy as well. The APK uses the project's development certificate. A locally generated debug key will differ. Keep signing files private. A production release needs protected signing and an upgrade plan. Switching keys may require uninstalling and losing local data.

## Report a vulnerability

Use [GitHub private vulnerability reporting](https://github.com/jpm5109/Chainline/security/advisories/new) if enabled. If unavailable, open an issue asking for a private contact channel without sharing sensitive details. Include the version, Android version, impact and minimal reproduction steps privately. Never include real goal names, private keys or tokens.
