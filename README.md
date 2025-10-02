# Android DRM Video Player

A modern Android video player application built with Kotlin and Jetpack Compose that supports DRM-protected content and adaptive bitrate streaming with manual resolution selection.

## Features

- ✅ **ExoPlayer Integration**: Uses ExoPlayer 2.19.1 for robust video playback
- ✅ **DRM Support**: Widevine DRM support for protected content
- ✅ **Adaptive Streaming**: DASH (MPD) manifest support
- ✅ **Resolution Selection**: Manual quality switching with interactive UI
- ✅ **Modern UI**: Built with Jetpack Compose and Material Design 3
- ✅ **Playback Controls**: Play, pause, scrub, and restart functionality

## Technical Stack

- **Language**: Kotlin
- **UI Framework**: Jetpack Compose
- **Video Player**: ExoPlayer 2.19.1
- **DRM**: Widevine
- **Architecture**: MVVM with Compose

## Project Structure

```
app/src/main/java/com/example/drm/
├── ui/
│   ├── PlayerScreen.kt          # Main video player UI
│   └── theme/                   # Material Design theme
├── model/
│   └── VideoTrackOption.kt      # Data model for video tracks
├── utils/
│   └── TrackUtils.kt           # Track parsing utilities
└── MainActivity.kt             # Entry point
```

## Setup Instructions

1. **Clone the repository**:
   ```bash
   git clone <repository-url>
   cd DRM
   ```

2. **Open in Android Studio**:
   - Open Android Studio
   - Select "Open an existing project"
   - Navigate to the DRM folder

3. **Build and run**:
   - Connect an Android device or start an emulator
   - Click "Run" or press Ctrl+R (Cmd+R on Mac)

## Configuration

### Testing URLs

The app is currently configured with test content. You can modify the URLs in `MainActivity.kt`:

```kotlin
// Non-DRM content (for testing)
private val manifestUrl = "https://storage.googleapis.com/wvmedia/clear/vp9/tears/tears.mpd"
private val licenseUrl = ""

// DRM-protected content
// private val manifestUrl = "https://bitmovin-a.akamaihd.net/content/art-of-motion_drm/mpds/11331.mpd"
// private val licenseUrl = "https://cwip-shaka-proxy.appspot.com/no_auth"
```

### Permissions

The app requires the following permissions (already configured in AndroidManifest.xml):
- `INTERNET` - For network access
- `ACCESS_NETWORK_STATE` - For network state monitoring

## Usage

1. **Launch the app** - Video will start playing automatically
2. **View available resolutions** - Scroll down to see quality options
3. **Select resolution** - Tap any resolution card to switch quality
4. **Control playback** - Use the player controls or bottom buttons

## Key Components

### PlayerScreen.kt
- Main Compose UI for video playback
- Handles ExoPlayer lifecycle
- Manages resolution selection UI
- Provides playback controls

### TrackUtils.kt
- Extracts video track information from ExoPlayer
- Builds list of available resolutions
- Compatible with ExoPlayer 2.x API

### VideoTrackOption.kt
- Data class representing a video quality option
- Contains resolution, bitrate, and track metadata

## Requirements

- **Android API Level**: 24+ (Android 7.0)
- **Target SDK**: 34
- **Compile SDK**: 35
- **Kotlin**: 2.0.21
- **Gradle**: 8.7.1

## Dependencies

- ExoPlayer 2.19.1 (core, ui, dash, hls, smoothstreaming)
- Jetpack Compose BOM 2024.09.02
- Material Design 3
- AndroidX Lifecycle components

## Building

The project uses Gradle for building. Key build commands:

```bash
# Build debug APK
./gradlew assembleDebug

# Build release APK
./gradlew assembleRelease

# Run tests
./gradlew test

# Clean build
./gradlew clean build
```

## License

This project is for demonstration purposes. Please ensure you have proper licensing for any DRM-protected content you use with this player.

## Contributing

1. Fork the repository
2. Create a feature branch
3. Make your changes
4. Test thoroughly
5. Submit a pull request

## Troubleshooting

### Common Issues

1. **"Player Idle" - No video loading**
   - Check internet connectivity
   - Verify manifest URL is accessible
   - Ensure INTERNET permission is granted

2. **DRM License Errors**
   - Verify license server URL
   - Check device DRM capabilities
   - Ensure proper Widevine support

3. **No Resolution Options**
   - Confirm using MPD manifest (not MP4)
   - Check that manifest contains multiple bitrates
   - Verify ExoPlayer track parsing

### Logs

Enable detailed logging by filtering Android Studio Logcat for tag: `DRMPlayer`
