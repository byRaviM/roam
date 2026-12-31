# Building and releasing

## Build

You need JDK 17 or newer and the Android SDK with platform 37. Set `ANDROID_HOME`, or put `sdk.dir=/path/to/sdk` in `local.properties`.

```sh
./gradlew :app:assembleDebug
```

Libraries come from Google's mirror of Maven Central first, because Maven Central limits shared build machines.

## Test

```sh
./gradlew :app:testDebugUnitTest
```

| Test | Checks |
|---|---|
| `TravelsTest` | Dates, next trip, statistics, search, the file format, the AdventureLog import |
| `StoreTest` | Saving, restarting, unreadable files, backup and restore, opening the app |
| `PicturesTest` | Walks through every screen, and saves a picture of each in `build/pictures` |

The tests run on your computer with Robolectric. It has no OpenGL, so the globe is blank in those pictures. Check the globe, the widget and the Drive file picker on a phone.

## Release

Android only updates an app in place when the new version has the **same signing key**. The key is not in this repository. The owner keeps `roam-release.jks` and its `signing.properties`. If the key is lost, the next version has to be installed fresh, after a backup and a restore.

1. Put `signing.properties` in the project folder, and set `storeFile` in it to where the key is. Git ignores both files.
2. Raise `versionCode` and `versionName` in `app/build.gradle.kts`.
3. Run the tests, then `./gradlew :app:assembleRelease`.
4. Check the result with `apksigner verify --print-certs app/build/outputs/apk/release/app-release.apk`. The SHA-256 of the certificate must be `29b7020991e4036173d3426d0ad104bf1e2f9884f22c11b68b7e834d6ec82133`.
5. Make a GitHub release tagged `v<versionName>` and attach the APK.
6. Update [the handoff](HANDOFF.md).

## Pictures for the README

`tools/readme/` draws them with the app's own shader, map, fonts and screenshots. You need Node with Playwright and its Chromium, and Python with Pillow.

```sh
./gradlew :app:testDebugUnitTest    # fresh screenshots
node tools/readme/build.js          # everything, about two minutes
node tools/readme/build.js trip-wide trip-narrow    # or only some
```

`social-preview.jpg` is the card GitHub shows when someone shares a link. After a change, upload it again under Settings > General > Social preview.

Each picture has a wide version for a computer and a narrow one for a phone. The words are in `pages.js`, so change them there when the app changes, and update the matching `alt` text in the README.
