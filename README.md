# OPX

OPX is a small top-down pixel-art survival and crafting game for Android.

## Project
- Android wrapper: Java + WebView
- Game: HTML5 Canvas + JavaScript
- Orientation: landscape
- Minimum Android version: Android 7.0 (API 24)

## Build
This repository contains the Android Studio/Gradle project. Add or maintain the GitHub Actions workflow separately under `.github/workflows/build.yml`.

## Notes
The game stores local progress in browser local storage through Android WebView DOM storage.
