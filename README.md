# SpeedGuard Android

SpeedGuard monitors GPS speed and uses OpenStreetMap `maxspeed` tags to find the speed limit for the nearest mapped road. Its default early-warning threshold is **5 km/h below** the mapped limit. It provides Android text notifications and spoken TTS alerts.

## Build an installable APK with GitHub Actions

This project includes `.github/workflows/build.yml`, which runs unit tests and builds a debug APK on GitHub-hosted Android build machines.

1. Create a new GitHub repository (private is fine).
2. Upload **all contents of this folder**, including the hidden `.github` directory. Do not upload the outer ZIP file itself.
3. Open the repository's **Actions** tab.
4. Select **Build APK**, then **Run workflow** (or push a commit to trigger it).
5. When the run completes, open it and download the **SpeedGuard-debug-apk** artifact.
6. Extract `app-debug.apk`, transfer it to your Android phone, and install it. Android may ask you to allow installation from that source.

## Important limitations

- Speed limits are read from OpenStreetMap `maxspeed` tags through the public Overpass API. UAE coverage is incomplete and the nearest-road match can be wrong. The app deliberately shows the limit as unavailable when it cannot find a tagged limit; it must not be treated as a replacement for posted road signs.
- Background location and notifications require Android permissions. Start monitoring before driving and do not interact with the phone while driving.
- Trip history/statistics and additional TTS languages are not implemented in this version.
- This is a debug APK, not a Play Store release-signed build.

## Local development

Open the folder in Android Studio (Koala or newer), allow Gradle sync, then run the `app` configuration on an Android device with Google Play services. The CI workflow runs `gradle test assembleDebug`.
