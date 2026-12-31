# TravelMate

**A Multi-Sensor Mobile Application for Smart and Muslim-Friendly Travel Assistance**

*Explore Smarter. Travel with Confidence.*

TravelMate is an Android application developed by JAVON GROUP for the ICT602 group project at Universiti Teknologi MARA (UiTM). It brings navigation, language assistance, Qiblah direction, currency conversion and travel planning together in a single travel dashboard.

## Project information

| Item | Details |
| --- | --- |
| Course | ICT602 — Mobile Application |
| Programme | Bachelor of Information Technology (Hons.) |
| Institution | Universiti Teknologi MARA (UiTM) |
| Development team | JAVON GROUP |
| Application version | 1.0 |
| Package / application ID | `com.example.travelmatev2` |
| Platform | Android |
| UI theme | Midnight Navy & Muted Gold |
| Repository | [TravelMate-ICT602](https://github.com/fairuz8sulaiman/TravelMate-ICT602) |
| Official release branch | [`main`](https://github.com/fairuz8sulaiman/TravelMate-ICT602/tree/main) |
| Development branch | [`dev-fairuz`](https://github.com/fairuz8sulaiman/TravelMate-ICT602/tree/dev-fairuz) |

## Features

### Four core mobile features

| Feature | Functionality | Hardware, sensors and services |
| --- | --- | --- |
| Smart Navigation | Current location, nearby travel services and destination navigation through a compatible maps application. | GPS, Android location services and external navigation intents |
| Camera Translator | Capture a full-resolution photo or choose an image, recognise Latin, Chinese or Japanese text, translate recognised text, and copy, listen to or share the result. | Camera, Android Photo Picker, FileProvider, Google ML Kit OCR and translation, Text-to-Speech |
| Voice Translator | Two-way Traveller and Local conversation, speech or typed input, translation, playback, sharing and session conversation history. | Microphone, Android speech recognition, Google ML Kit translation and Text-to-Speech |
| Qiblah Finder | Calculate the Qiblah bearing from the user's location and display direction using device orientation. | GPS, magnetometer and accelerometer |

### Additional travel utilities

- **Advanced Currency Converter:** searchable currencies, automatic conversion, currency swapping, exchange-rate refresh, cached rates and update timestamps, saved conversion history and favourites. Exchange rates are obtained from ExchangeRate-API, not invented by the application.
- **My Journey:** create, view, edit and delete trip records; store destinations, departure/return dates and notes; show total, upcoming, ongoing and completed trips. Firestore listeners provide real-time updates, with cache and pending-write status.
- **Account and Profile:** email/password registration and login, password reset, session handling, display-name editing, Firestore profile synchronisation and personalised travel statistics.
- **About:** developer information, usage instructions, feature and technology descriptions, service acknowledgements and a GitHub repository link.

## ICT602 requirement coverage

| Requirement | TravelMate implementation |
| --- | --- |
| Online database | Cloud Firestore for user profiles and trip records |
| Authentication | Firebase Authentication (email and password) |
| Four core mobile features | Smart Navigation, Camera Translator, Voice Translator and Qiblah Finder |
| Application information processing | Location processing, text recognition, language translation, Qiblah bearing calculation and exchange-rate conversion |
| UI design and user interaction | Midnight Navy & Muted Gold theme, Material Components, responsive forms and bottom navigation |
| User feedback | Loading, error and retry states, permission prompts, status messages and confirmations |
| APIs, hardware and sensors | ExchangeRate-API, ML Kit, Android location and speech services, camera, microphone and orientation sensors |
| About page | Full developer details, user guide and repository link |

## Technology stack

| Component | Technology |
| --- | --- |
| Programming language | Java (source and target compatibility: Java 11) |
| Interface | Android XML layouts, Material Components, AndroidX |
| Build system | Gradle, Groovy build scripts, version catalog |
| Android SDK | Minimum API 24 (Android 7.0), target API 35, compile API 36 |
| Development environment | Android Studio; existing verified JDK 21 environment |
| Backend | Firebase Authentication, Cloud Firestore |
| Language processing | Google ML Kit, Android speech recognition and Text-to-Speech |
| Exchange-rate data | ExchangeRate-API |
| Version control | Git and GitHub |

The Gradle wrapper and version catalog in the repository define the dependency versions. Do not upgrade the Android Gradle Plugin, SDK target or libraries solely to remove update warnings immediately before submission.

## Getting started

### Prerequisites

- Android Studio and the Android SDK Platform 36.
- A compatible Android Studio JDK/JBR. The project has been built with JDK 21 while compiling Java source at language level 11.
- Git and an internet connection for dependency downloads and Firebase access.
- An Android device or emulator running API 24 or later (API 35 was used during development).
- Access to the shared Firebase project, or a separately configured Firebase project for independent evaluation.

### 1. Clone the repository

Open PowerShell or the Android Studio terminal:

```powershell
git clone https://github.com/fairuz8sulaiman/TravelMate-ICT602.git
Set-Location TravelMate-ICT602

git fetch origin
git switch main
git pull --ff-only origin main
```

The main branch contains the official TravelMate v1.0 submission. The dev-fairuz branch is retained as the development reference.

Open the repository's root folder in Android Studio (the folder containing `settings.gradle` and `gradlew.bat`).

## Firebase setup guide

TravelMate already contains Firebase Gradle integration. Do not replace its build scripts with generic Firebase examples.

### Option A — Use the shared TravelMate Firebase project (team members)

1. Open the [Firebase Console](https://console.firebase.google.com/) and sign in with the Google account invited by the project administrator.
2. Accept the project invitation if one was sent.
3. Select the existing **TravelMate-ICT602** project.
4. Open **Project settings → General → Your apps**.
5. Select the registered Android app with package name `com.example.travelmatev2`.
6. Download its `google-services.json`.
7. Place the file at the exact location below:

```text
TravelMate-ICT602/
└── app/
    ├── build.gradle
    ├── google-services.json
    └── src/
```

8. Confirm that the shared project already has Email/Password Authentication and Cloud Firestore enabled.

Team members do not need to create separate databases. Adding project members and assigning roles is done in **Project settings → Users and permissions**. Grant only the access needed; an Owner can manage project permissions, billing configuration and project deletion.

### Option B — Set up a separate Firebase project (independent evaluation)

Use this option only when access to the shared project is unavailable.

1. Open the [Firebase Console](https://console.firebase.google.com/) and create a new Firebase project.
2. Add an Android app. Enter the exact package name:

   ```text
   com.example.travelmatev2
   ```

3. Download the generated `google-services.json` and place it inside the local `app/` folder.
4. In **Authentication → Sign-in method**, enable the **Email/Password** provider and save.
5. Open **Firestore Database**, create a Cloud Firestore database (Standard edition, default database), choose a suitable location and start in production mode.
6. Open the **Rules** tab and publish the owner-restricted rules described below.
7. Sync and build the Android project. Register a new test account in TravelMate.

An independent Firebase project has its own users and data. Existing team accounts and trip records will not automatically transfer to it.

### Firestore data structure

```text
users/
└── {uid}/
    ├── uid
    └── trips/
        └── {tripId}/
            ├── destination
            ├── departureDate
            ├── returnDate
            ├── notes
            └── server timestamp fields
```

The profile repository writes additional account metadata. Trip dates are stored as calendar-date strings in the format `yyyy-MM-dd`. The current security policy also reserves UID-scoped collections named `currency_history` and `currency_favourites`; this permission alone does not imply that the converter synchronises local history or favourites to Firestore.

### Firestore security rules

The shared project uses an authenticated user-ownership policy. For an independent Firebase project, publish the same rule set:

```text
rules_version = '2';

service cloud.firestore {
  match /databases/{database}/documents {
    function isOwner(userId) {
      return request.auth != null
          && request.auth.uid == userId;
    }

    match /users/{userId} {
      allow read: if isOwner(userId);

      allow create, update: if isOwner(userId)
          && request.resource.data.uid == userId;

      allow delete: if false;

      match /trips/{tripId} {
        allow read, create, update, delete: if isOwner(userId);
      }

      match /currency_history/{historyId} {
        allow read, create, update, delete: if isOwner(userId);
      }

      match /currency_favourites/{favouriteId} {
        allow read, create, update, delete: if isOwner(userId);
      }
    }

    match /{document=**} {
      allow read, write: if false;
    }
  }
}
```

These rules restrict client access to the authenticated user's own path and reject other paths. Trip input validation is performed by the application repository; the rules above do not enforce a complete document-field schema. Do not switch to unrestricted test rules to resolve a permission error.

Project administrators manage the published rules in the Firebase console. Editing documentation or a local rules file does not deploy rules to Firebase.

### Firebase configuration file protection

The repository intentionally ignores `app/google-services.json`. Although it is an Android client configuration file rather than an administrator credential, keep the team's project configuration out of public commits as agreed.

Verify after placing it:

```powershell
Test-Path ".\app\google-services.json"
git check-ignore -v app/google-services.json
git ls-files app/google-services.json
```

Expected: `True`, a matching ignore rule, and no tracked file output.

Never commit service-account private keys, passwords, test-user credentials or other administrator secrets. Do not put a Firebase administrator key inside the Android app.

## Build and run

1. From Android Studio, use **Sync Project with Gradle Files**.
2. Wait for dependencies to resolve.
3. Select an emulator or physical device.
4. Build and launch the `app` configuration.

Windows PowerShell build (adjust the JBR path if your Android Studio installation differs):

```powershell
$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"
$env:Path = "$env:JAVA_HOME\bin;$env:Path"

java -version

.\gradlew :app:processDebugGoogleServices :app:assembleDebug --no-watch-fs --console=plain
```

The resulting debug APK is located at:

```text
app/build/outputs/apk/debug/app-debug.apk
```

To install using ADB when exactly one device is connected:

```powershell
$env:Path = "$env:LOCALAPPDATA\Android\Sdk\platform-tools;$env:Path"
adb devices
adb install -r ".\app\build\outputs\apk\debug\app-debug.apk"
```

Launch TravelMate on the device. The first launch requires a Firebase account registration or sign-in. A compatible maps app, recognition service and TTS engine may be needed for particular features.

## User guide

| Module | How to use |
| --- | --- |
| Authentication | Register with your email, display name and password, or sign in. Use Forgot Password if needed. |
| Home and Tools | Open a core feature or the Currency Converter from either dashboard. |
| Smart Navigation | Grant location access, enable device location services, find your current location or select a destination and open a compatible navigation app. |
| Camera Translator | Capture or select a photo, choose languages, recognise text and translate it. Copy, listen to or share the result. |
| Voice Translator | Select Traveller and Local languages. Use the appropriate microphone or type a message and translate; replay or share results. |
| Qiblah Finder | Allow location access. Hold the device flat and rotate it to align with the calculated Qiblah direction. Keep away from magnetic interference. |
| Currency Converter | Select two currencies, enter an amount and review the rate and timestamp. Refresh, swap, save conversions or manage favourites. |
| My Journey | Open Trips, create a trip with destination and dates, and optionally add notes. Edit or delete trips as required. Check the sync status. |
| Profile | View and edit account information, see trip statistics, reset your password or log out. |
| About | View developer information, instructions, technologies and the repository link. |

## Permissions and operating conditions

- Internet and network state are used by Firebase, rate retrieval and online services.
- Approximate or precise location is requested where needed for navigation and Qiblah; accurate location depends on the device.
- Camera and microphone permissions are requested for their respective features.
- Camera, microphone, GPS and orientation sensors are declared optional hardware; availability varies by device.
- ML Kit translation models may need an initial download. Voice recognition availability and offline behaviour depend on the installed speech service and language.
- Exchange-rate data may be cached. Check the last-updated timestamp; conversions are indicative and do not represent guaranteed bank or merchant rates.
- Qiblah accuracy depends on location and sensor calibration. Use a physical device where possible; emulator sensor behaviour may differ.
- Cloud Firestore can display cached data and locally pending writes. An offline operation is not necessarily acknowledged by the server until reconnecting.

## Repository structure

```text
TravelMate-ICT602/
├── app/
│   ├── build.gradle
│   └── src/main/
│       ├── AndroidManifest.xml
│       ├── java/com/example/travelmatev2/
│       │   ├── SplashActivity.java
│       │   ├── AuthActivity.java
│       │   ├── MainActivity.java
│       │   ├── HomeFragment.java
│       │   ├── ToolsFragment.java
│       │   ├── TripsFragment.java
│       │   ├── ProfileFragment.java
│       │   ├── AboutFragment.java
│       │   ├── SmartNavigationActivity.java
│       │   ├── CameraTranslatorActivity.java
│       │   ├── VoiceTranslatorActivity.java
│       │   ├── QiblahFinderActivity.java
│       │   ├── QiblahCompassView.java
│       │   ├── CurrencyConverterActivity.java
│       │   ├── CurrencyRepository.java
│       │   ├── FirestoreRepository.java
│       │   ├── Trip.java
│       │   ├── TripRepository.java
│       │   └── TripAdapter.java
│       └── res/
├── gradle/
│   ├── libs.versions.toml
│   └── wrapper/
├── build.gradle
├── settings.gradle
├── gradlew.bat
└── README.md
```

## Group collaboration

Each developer should work on a separate branch and communicate changes before merging shared files.

Create an individual branch from the current integration branch (replace `member-name` with your own branch suffix):

```powershell
git fetch origin
git switch main
git pull --ff-only origin main
git switch -c dev-member-name
```

After making and building your changes:

```powershell
git status --short
git diff --check

# Stage only the files you intend to share.
# Example:
git add README.md
git diff --cached --stat
git diff --cached --check
git commit -m "docs: update project documentation"
git push -u origin dev-member-name
```

Open a pull request on GitHub targeting the team's agreed integration branch. Review the changes, resolve conflicts together and build before merging. Merge the final, tested integration branch into `main` only after team approval. Never force-push or overwrite another member's work to resolve a conflict.

## Testing and submission

The feature implementations have been integrated incrementally. The My Journey integration build at checkpoint FT-09J completed successfully; a successful build demonstrates compilation, not that every runtime path has passed functional testing.

Before submission, verify the current build on a device or emulator:

- [ ] Login, registration, password reset, restart/session handling and logout.
- [ ] Smart Navigation, location permission denial and GPS behaviour.
- [ ] Camera capture, photo selection, OCR and translation.
- [ ] Voice recognition, two-way translation and playback.
- [ ] Qiblah bearing and orientation behaviour.
- [ ] Currency rates, swapping, caching, history and favourites.
- [ ] Trip creation, editing, deletion, date validation and UID isolation.
- [ ] Real-time Profile travel statistics and Firestore synchronization.
- [ ] About sections, developer names, user guide and GitHub link.
- [ ] Latest APK installation, navigation and crash-free basic flows.
- [ ] Final repository branch, documentation and submitted APK.

### Common troubleshooting

| Problem | Suggested action |
| --- | --- |
| Missing `google-services.json` | Confirm the filename and `app/` folder placement. Download the config for the correct Android package. |
| No matching client found for package name | Confirm `com.example.travelmatev2` in the Firebase app registration and Gradle application ID. |
| Firebase login fails | Confirm Email/Password is enabled, the credentials are correct and the network is available. |
| Firestore permission denied | Confirm the user is signed in, the UID matches the document path and the owner-restricted rules are published. |
| Gradle Java error | Use the configured Android Studio JBR and verify `java -version`. |
| OCR / translation model unavailable | Check connectivity, model download status, supported language and device storage. |
| Microphone or maps service unavailable | Confirm device support, permissions and the presence of a compatible service or app. |
| Qiblah compass unavailable | Use a device with a working magnetometer and accelerometer and avoid magnetic interference. |
| Currency API unavailable | Retry after checking connectivity; verify whether cached rates and timestamps are available. |
| ADB device not detected | Open an emulator or enable USB debugging and check `adb devices`. |

## Developers

**JAVON GROUP**
Universiti Teknologi MARA (UiTM) — ICT602

| Developer | Role |
| --- | --- |
| Muhammad Faiz bin Abd Razak | Application Developer |
| Muhammad Nasrullah bin Ismail | Application Developer |
| Muhammad Syakir bin Muhammad Farid | Application Developer |
| Mohd Fairuz bin Sulaiman | Application Developer |

## Acknowledgements and references

- [Android Developers](https://developer.android.com/) — Android platform documentation.
- [Material Components for Android](https://github.com/material-components/material-components-android) — UI components.
- [Firebase Android setup](https://firebase.google.com/docs/android/setup) — project registration and Android configuration.
- [Firebase Authentication — email/password](https://firebase.google.com/docs/auth/android/password-auth) — account authentication.
- [Cloud Firestore quickstart](https://firebase.google.com/docs/firestore/quickstart) — database setup.
- [Firebase project access](https://firebase.google.com/docs/projects/iam/overview) — project member permissions.
- [Google ML Kit](https://developers.google.com/ml-kit) — on-device text recognition and translation.
- Rates by [ExchangeRate-API](https://www.exchangerate-api.com/).

Third-party libraries and services remain subject to their respective terms and licences. TravelMate is an academic group project; do not assume a separate open-source licence has been granted merely because its source is available on GitHub.

---

Developed by **JAVON GROUP**.
