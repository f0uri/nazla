# نزلة — Nazla

An Android app that shows what every app installed on your phone can actually do:
declared permissions in plain language, install source, target Android version,
install and update dates, whether it asks for internet, and a plain risk read.

Everything is read on the device. No account, no server, no analytics.

## What it reads, and what it cannot see

From `PackageManager` only:

- declared permissions (`GET_PERMISSIONS`)
- install source (`getInstallSourceInfo`, API 30+; `getInstallerPackageName` below)
- `targetSdkVersion`, `versionName`, `versionCode`
- `firstInstallTime`, `lastUpdateTime`
- the `FLAG_DEBUGGABLE` and `FLAG_SYSTEM` flags
- the signing certificate SHA-256

It cannot see network traffic, tracking SDKs, live camera or microphone use, or what an
app does with the data it collects. Those need a VPN service, APK decompilation or the
system's own indicators. The app says this on its own "what I can't see" screen, and the
copy never says an app *does* something, only that it *can*.

## Permissions the app declares

| Permission | Why |
|---|---|
| `QUERY_ALL_PACKAGES` | listing installed apps on Android 11+ |
| `INTERNET` | checking for and downloading an update of Nazla itself |
| `REQUEST_INSTALL_PACKAGES` | installing that update |

Nothing else. No notifications, no foreground service, no usage stats, no VPN.

## Risk read

Three levels, no score: fine, worth a look, high. Every level comes with the reasons that
produced it, and each reason is one fact from the system. The rules live in
`app/src/main/java/com/youssef/nazla/risk/RiskEngine.kt` and are covered by
`app/src/test/java/com/youssef/nazla/risk/RiskEngineTest.kt`.

## Build

Set B: AGP 8.9.1, Gradle 8.11.1, JDK 17, compileSdk/targetSdk 36, minSdk 26, Kotlin 2.0.21.

```
gradle :app:assembleRelease
```

Release signing comes from the environment only; there is no debug fallback:

```
NAZLA_KEYSTORE_PATH, NAZLA_STORE_PASSWORD, NAZLA_KEY_ALIAS, NAZLA_KEY_PASSWORD
```

## OTA

The release tag carries the versionCode (`apk-v<N>`) and the asset is always
`app-release.apk`. The app reads `https://api.github.com/repos/f0uri/nazla/releases/latest`,
compares the tag against `BuildConfig.VERSION_CODE`, downloads the APK to its cache and
hands it to the system installer through a FileProvider. `versionCode` is written in
`app/build.gradle.kts` only, and the workflow reads it from there to build the tag, so the
number can never drift between the app and the release.

## Licence

Private project.
