# Dynamic Island Pro — Android starter (v0.2)

Native Kotlin starter project, initially configured for OnePlus 7T (`hotdogb`) running LineageOS 23.2 / Android 16.

## Implemented in this source stage
- Bilingual Arabic/English launcher screen.
- Permission shortcuts for display-over-other-apps and notification access.
- Top-center floating pill with tap-to-expand/collapse behavior.
- Battery percentage and charging indication.
- Notification title/text preview through Android's NotificationListenerService.
- Notification content remains on-device; the app has no network permission.
- Density-aware sizing and an initial top offset intended for the OnePlus 7T notch area.

## Build APK
1. Open the `DynamicIslandPro` folder in Android Studio.
2. Install Android SDK Platform 35 (or a compatible newer platform) if prompted.
3. Sync the Gradle project.
4. Select **Build > Build Bundle(s) / APK(s) > Build APK(s)**.
5. The debug APK should be generated at `app/build/outputs/apk/debug/app-debug.apk`.

## Required user-granted access
- Display over other apps: needed for the floating island.
- Notification access: needed to show notifications. Android will show a system warning because this grants access to notification contents. Enable it only if you trust this app.

## Not yet implemented / not yet device-tested
Music transport controls, call-state UI, Bluetooth headset events, volume overlay, timers, navigation/live activities, download progress, per-app filters, editable position/size settings, boot restore, and polished animations are future stages. This source has not been compiled or tested on a physical OnePlus 7T in this environment. It is not a ready-to-install APK.

## Compatibility note
LineageOS builds and Android background-service restrictions can vary. The current service is started from the visible app screen. Keep the app available while testing; persistent foreground-service behavior and reboot restoration need a separate implementation and device validation.
