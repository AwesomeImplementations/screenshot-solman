# Building Screenshot Solman

## Prerequisites

To build this Android application, you need:

1. **Android Studio** (Arctic Fox or newer recommended)
   - Download from: https://developer.android.com/studio
   
2. **Android SDK** with the following components:
   - Android SDK Platform 34 (API Level 34)
   - Android SDK Build-Tools 34.0.0 or higher
   - Android SDK Platform-Tools
   - Android Emulator (for testing)

3. **Java Development Kit (JDK)**
   - JDK 17 (included with Android Studio)

## Build Instructions

### Using Android Studio

1. Open Android Studio
2. Select "Open an Existing Project"
3. Navigate to the `screenshot-solman` directory
4. Wait for Gradle sync to complete
5. Click the "Run" button (green play icon) or press Shift+F10
6. Select a connected device or emulator

### Using Command Line

#### Build Debug APK
```bash
./gradlew assembleDebug
```

The APK will be generated at:
```
app/build/outputs/apk/debug/app-debug.apk
```

#### Build Release APK
```bash
./gradlew assembleRelease
```

Note: You'll need to configure signing for release builds.

#### Install on Connected Device
```bash
./gradlew installDebug
```

#### Run Tests
```bash
./gradlew test
```

#### Clean Build
```bash
./gradlew clean
```

## Project Structure

```
screenshot-solman/
├── app/
│   ├── src/
│   │   └── main/
│   │       ├── java/com/awesomeimplementations/screenshotsolman/
│   │       │   ├── data/          # Database, DAO, Repository
│   │       │   ├── model/         # Data models
│   │       │   ├── service/       # Background services
│   │       │   └── ui/            # Activities, ViewModels, Adapters
│   │       ├── res/               # Resources (layouts, strings, etc.)
│   │       └── AndroidManifest.xml
│   └── build.gradle               # App-level Gradle configuration
├── gradle/                         # Gradle wrapper files
├── build.gradle                    # Project-level Gradle configuration
├── settings.gradle                 # Project settings
└── README.md                       # Project documentation
```

## Troubleshooting

### Gradle Sync Failed
- Ensure you have a stable internet connection
- Check that Android SDK is properly installed
- Try "File > Invalidate Caches / Restart" in Android Studio

### Build Errors
- Make sure you have the correct SDK version installed (API 34)
- Update Gradle if prompted
- Check the error messages for missing dependencies

### Permission Issues
- Grant storage and notification permissions when running the app
- For Android 11+, ensure "All files access" is granted if needed

## Development

### Adding Dependencies
Add dependencies in `app/build.gradle` under the `dependencies` block.

### Database Schema Changes
If you modify the Room database schema:
1. Increment the version number in `AppDatabase.kt`
2. Implement a migration strategy or use `.fallbackToDestructiveMigration()`

### Adding New Features
Follow the MVVM architecture pattern:
- Models in `model/`
- Database operations in `data/`
- UI components in `ui/`
- Background tasks in `service/`

## Testing on Physical Device

1. Enable Developer Options on your Android device
2. Enable USB Debugging
3. Connect device via USB
4. Authorize the computer on your device
5. Run the app from Android Studio

## Minimum Requirements

- **Min SDK:** API 24 (Android 7.0)
- **Target SDK:** API 34 (Android 14)
- **Compile SDK:** API 34
