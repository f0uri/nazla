# نزلة — Nazla

An Android app that saves Instagram reels to the phone and plays them back inside the app.

No account, no server of ours, no analytics. Paste a reel link or share one to Nazla from
the Instagram app; it resolves the video file, previews it, and saves it to `Movies/Nazla`.

## How a reel is resolved

Instagram embeds the progressive MP4 list in the page it serves to logged-out viewers.
Nazla fetches that page through a reader that returns it as-is (`https://r.jina.ai/<reel url>`
with `x-return-format: html`) and reads the `video_versions` list out of the HTML, plus the
thumbnail from `image_versions2` and the caption from `og:title`. The parser lives in
`app/src/main/java/com/youssef/nazla/data/ReelResolver.kt`.

The CDN links Instagram hands out are signed and expire, so a download re-resolves the page
first instead of reusing the link it previewed. A preview streams the CDN file directly and
writes nothing to the phone.

## What it does

- Share a reel to Nazla (text or HTML share intent), or paste a link and tap download.
- Preview streams the video before anything is saved.
- Save downloads the file with a live percentage and byte count, and can be cancelled.
- Library keeps every saved reel with its thumbnail, size and date; each row opens a sheet
  with play, save a copy, share the link, open in Instagram, remove.
- Player with custom controls, and a mini player docked above the tab bar that resumes at
  the same position because the app keeps a single player.
- Settings: dark mode, language (Arabic or English, applied through a picker), tap sound,
  haptics, and update check.
- Interface text is Modern Standard Arabic, or English when the language is switched.

## Permissions the app declares

| Permission | Why |
|---|---|
| `INTERNET` | reading the reel page and downloading the video |
| `REQUEST_INSTALL_PACKAGES` | installing an update of Nazla itself |
| `WRITE_EXTERNAL_STORAGE` (maxSdk 28) | writing into `Movies/Nazla` on Android 8 and 9 |

Nothing else. No notifications, no foreground service, no contacts, no storage permission on
Android 10 and up: the video goes in through MediaStore.

## Builds and updates

Every push to `main` builds a signed release APK on GitHub Actions and publishes it at
`https://github.com/f0uri/nazla/releases/tag/apk-v<versionCode>`. The app checks the newest
release on launch of Settings → Updates, downloads it, and hands it to the system installer.
Distribution is this release channel only; the app is not on Play.

Screenshots of every screen are rendered from the real composables on each push by the
`Screens` workflow and uploaded as a build artifact.

## Branches

`main` is this app. The installed-app audit prototype (permissions in plain language,
install source, risk read) is kept on the `audit-app` branch, with its own README there.

## Licence

نزلة is licensed under the GNU General Public License, version 3. It uses
[NewPipeExtractor](https://github.com/TeamNewPipe/NewPipeExtractor), which is GPL-3.0, so the app
as a whole carries that licence: the source stays public, anyone may use and sell it, and nobody
may ship a closed version of it.
