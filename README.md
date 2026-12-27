# Colorful Tetris — Android project

A portrait Android Tetris-style game written in Kotlin using a custom Canvas view.

## Included
- Modern colorful neon-style interface and home screen
- Classic mode (endless score challenge)
- Sprint mode (clear 20 lines to win)
- Seven tetromino shapes, next-piece preview, rotation and touch controls
- Swipe controls on the playfield
- Score, levels, line counter and increasing fall speed
- High score saved locally on the device
- Toggleable simple sound effects
- Pause, resume, restart and return-to-home flow

## Build an APK
1. Install Android Studio and Android SDK 35.
2. Open this project folder in Android Studio.
3. Allow Gradle to sync; install any SDK components Android Studio requests.
4. Choose **Build → Build Bundle(s) / APK(s) → Build APK(s)**.
5. Android Studio will show the APK location, normally:
   `app/build/outputs/apk/debug/app-debug.apk`

This ZIP contains source code, not a prebuilt APK. The project has not been compiled or device-tested in this environment.


## Build APK directly from your phone with GitHub Actions
1. Create a new **public or private** GitHub repository.
2. Upload all files and folders from this project to the repository root (including the hidden `.github` folder).
3. Open the repository's **Actions** tab and select **Build Android APK**.
4. Tap **Run workflow** (or push to the `main` branch to trigger a build).
5. When the run finishes successfully, open the run and download the `ColorfulTetris-debug-apk` artifact.
6. Extract the downloaded artifact ZIP on your phone and install `app-debug.apk`. Android may ask you to allow installs from your browser or file manager.

The workflow builds a debug APK in GitHub's cloud. This project is source code and has not been compiled or tested on a physical device here.
