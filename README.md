# Screenshot Solman

An Android app that helps you organize and manage your screenshots effectively.

## Features

- **Automatic Screenshot Detection**: Monitors your screenshot folder and notifies you when new screenshots are captured
- **Organization**: Name, tag, and categorize screenshots into custom folders
- **Search & Filter**: Quickly find screenshots by name, tags, or folder
- **Gallery View**: Browse all your screenshots in a grid layout
- **Screenshot Management**: 
  - Add custom names to screenshots
  - Apply multiple tags for easy categorization
  - Organize into custom folders
  - Share screenshots directly from the app
  - Delete unwanted screenshots
- **Quick Actions**: Get notifications with quick organize options when new screenshots are taken

## Requirements

- Android 7.0 (API 24) or higher
- Storage permissions for accessing screenshots
- Notification permissions (Android 13+) for screenshot alerts

## Installation

1. Clone the repository
2. Open the project in Android Studio
3. Build and run the app on your device or emulator

## Permissions

The app requires the following permissions:
- **Read External Storage / Read Media Images**: To access and display screenshots
- **Write External Storage** (Android 9 and below): To organize screenshots into folders
- **Post Notifications** (Android 13+): To show alerts when new screenshots are captured

## Usage

1. **First Launch**: Grant the necessary permissions when prompted
2. **Automatic Monitoring**: The app will start monitoring for new screenshots
3. **Organize Screenshots**: 
   - Tap on any screenshot to open the detail view
   - Add a custom name
   - Add tags (comma-separated)
   - Select or create a folder
   - Save your changes
4. **Search**: Use the search bar to find screenshots by name or tags
5. **Filter by Folder**: Use the folder chips to filter screenshots by category
6. **Share or Delete**: From the detail view, you can share or delete screenshots

## Technical Stack

- **Language**: Kotlin
- **Architecture**: MVVM (Model-View-ViewModel)
- **Database**: Room Persistence Library
- **UI**: Material Design Components
- **Image Loading**: Glide
- **Concurrency**: Kotlin Coroutines
- **Monitoring**: FileObserver for screenshot detection

## License

This project is open source and available under the MIT License.