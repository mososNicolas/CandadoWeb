# CandadoWeb

An anti-impulse website blocker for Android. Entries added to the blocklist cannot be removed or edited from the app, and the system screens that would disable it are guarded behind a math challenge.

No Internet permission. No telemetry. No third-party libraries beyond the Kotlin standard library.

## Screenshots

<p align="center">
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/1.jpg" width="30%" alt="Main screen with protection armed">
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/2.jpg" width="30%" alt="Password prompt for the blocklist">
  <img src="fastlane/metadata/android/en-US/images/phoneScreenshots/3.jpg" width="30%" alt="Expanded permissions">
</p>

## Friction model

CandadoWeb adds friction against your own impulses. It is not a security boundary and not a parental control.

- **Permanent blocklist.** The app has no delete or edit operation.
- **Guarded settings.** Once all three permissions are active, app info, device admin, accessibility and uninstall screens for CandadoWeb are closed.
- **Grace window.** Solving a randomly generated linear system plus modular arithmetic suspends the guard for 60 seconds. A wrong answer discards the challenge.
- **List privacy.** Viewing the list requires a password (salted PBKDF2 hash). It only hides the list and cannot be recovered.

### Known limitations

- Safe mode and ADB bypass the protection. They are also the recovery path.
- Native apps are not blocked, only URLs shown in browsers.
- Most in-app WebViews do not expose their URL.
- Address bar view IDs can change between browser releases.
- Settings detection relies on English or Spanish system button labels.
- Developed with a Samsung Galaxy S24 FE (One UI) in mind; other devices may differ.

## Permissions

| Permission | Why |
|---|---|
| Accessibility service | Reads the browser address bar and Settings screens, then goes back or home |
| Device administrator | Prevents direct uninstallation. Declares no admin policies |
| `SYSTEM_ALERT_WINDOW` | Allows the block screen to be launched from the background |

All processing happens on the device. The manifest does not request `android.permission.INTERNET`.

## Build

Requirements: JDK 17 to 23 and Android SDK 36. Minimum Android version: 14 (API 34).

```sh
./gradlew assembleDebug
./gradlew assembleRelease   # unsigned APK
```

Output is written to `app/build/outputs/apk/`.

## Uninstall

Solve the challenge, deactivate the device administrator and uninstall within the 60-second window.

## License

Licensed under the GNU General Public License v3.0. See [LICENSE](LICENSE).