# Taher Wallpaper Engine

Offline Android live-wallpaper engine. No INTERNET permission, no accounts, no servers.
Min SDK 29 (Android 10), target SDK 35.

## Build

1. Install Android Studio (Ladybug or newer) with the Android SDK for API 35.
2. Open this folder. Android Studio creates the Gradle wrapper on first sync.
   (CLI alternative: `gradle wrapper --gradle-version 8.9` once, then `./gradlew`.)
3. Debug APK:  `./gradlew assembleDebug`   → app/build/outputs/apk/debug/
4. Release APK:
   - Create a keystore: `keytool -genkeypair -v -keystore release-keystore.jks -alias taher -keyalg RSA -keysize 2048 -validity 10000`
   - Copy keystore.properties.example to keystore.properties and fill it in.
   - `./gradlew assembleRelease` → app/build/outputs/apk/release/

Without keystore.properties the release build is produced unsigned.

## Use

1. My Wallpapers → "Import files" (system picker) or "Folder" (pick a directory).
2. Tap a wallpaper to preview it, then "Set as live wallpaper". Android's own preview opens; confirm there.
3. Settings tune speed, loop, audio, fit/fill, brightness, dim, slideshow interval, random order, battery saver.
4. Collections → create one, add items, "Use as slideshow".

## Architecture

- `engine/TaherWallpaperService.kt`  WallpaperService. ExoPlayer for video, ImageDecoder + AnimatedImageDrawable for GIF/images, slideshow timer. Releases everything when hidden.
- `data/`  Room (wallpapers, collections, membership), DataStore (settings), SAF repository.
- `ui/`    Jetpack Compose, Material 3, bottom navigation with four tabs.
- `util/WallpaperLauncher.kt`  opens the native live wallpaper preview.

## Known limits (be aware before shipping)

- Live wallpapers do not appear on the lock screen on stock Android; the lock screen uses the system setting.
- Brightness and dim are applied to images and GIFs only. Video is drawn by ExoPlayer directly to the surface, so overlays cannot be applied without moving video into a GL pipeline.
- Video audio: live wallpapers may not receive audio focus on some devices, and some OEMs ignore volume.
- Video "position" and blur are not implemented.
- Static-image wallpapers are rendered by the live engine (so they remain animated-engine-compatible). Setting a still image as the system wallpaper via WallpaperManager is not exposed in this build.
- Files are referenced via persisted SAF URIs. If the source file is deleted or moved, the item fails to load.
