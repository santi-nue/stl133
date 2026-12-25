# URL Reader

A lightweight Android application that reads one HTTPS URL from an external text file, downloads the page, converts the HTML into readable text, and displays the result in a simple scrollable view.

The app is written entirely in Java. It does not use WebView, C++, AndroidX, or any third-party libraries.

## Features

- Reads the target URL from an external `url.txt` file.
- Supports HTTPS URLs only.
- Downloads page content using `HttpURLConnection`.
- Converts HTML into readable plain text.
- Displays the result in a selectable `TextView`.
- Creates the URL file automatically on first launch.
- Runs network operations on a background thread.
- Handles connection errors and HTTP error responses.
- Requires only the `INTERNET` permission.
- Includes a GitHub Actions workflow for building the APK.

## How It Works

1. The app looks for `url.txt` in its app-specific external files directory.
2. If the file does not exist, the app creates it with a default URL.
3. The app reads the first line of the file and checks that it starts with `https://`.
4. The page is downloaded on a background thread.
5. Scripts, styles, and HTML comments are removed.
6. The remaining HTML is converted into readable text using Android's `Html.fromHtml()`.
7. The text is displayed in a `TextView`.

Android's built-in HTML converter does not support every HTML tag, so complex pages may still contain unwanted text. [developer.android](https://developer.android.com/reference/android/text/Html.html?hl=en)

## Requirements

- Android Studio
- Java 17
- Android SDK Platform 35
- Android Build Tools 35.0.0
- Minimum Android version: Android 5.0 (API 21)
- Target Android version: API 35

## Project Structure

```text
URLReader/
├── .github/
│   └── workflows/
│       └── build-apk.yml
├── app/
│   ├── build.gradle
│   └── src/
│       └── main/
│           ├── AndroidManifest.xml
│           └── java/
│               └── com/
│                   └── example/
│                       └── urlreader/
│                           └── MainActivity.java
├── build.gradle
├── settings.gradle
└── README.md
```

## URL Configuration

The URL is stored in this file:

```text
/Android/data/com.example.urlreader/files/url.txt
```

The file must contain one HTTPS URL on the first line:

```text
https://example.com
```

If the file is missing, the app creates it automatically with:

```text
https://example.com
```

After editing the file, close and reopen the app to load the new URL.

### Editing the URL File

The `Android/data` folder is restricted on some Android versions. You can edit `url.txt` using:

- A USB connection and a computer's file explorer.
- Android Studio's Device Explorer.
- A file manager that supports restricted Android folders.

The app displays the exact file path when it creates the file.

## Permissions

The app requires only one permission:

```xml
<uses-permission android:name="android.permission.INTERNET" />
```

No storage permission is required because the URL file is stored in the app-specific external files directory.

## Build Configuration

### Root build.gradle

```gradle
plugins {
    id 'com.android.application' version '8.7.3' apply false
}
```

### settings.gradle

```gradle
pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}

rootProject.name = "URLReader"
include ':app'
```

### app/build.gradle

```gradle
plugins {
    id 'com.android.application'
}

android {
    namespace 'com.example.urlreader'
    compileSdk 35

    defaultConfig {
        applicationId "com.example.urlreader"
        minSdk 21
        targetSdk 35
        versionCode 1
        versionName "1.0"
    }

    compileOptions {
        sourceCompatibility JavaVersion.VERSION_17
        targetCompatibility JavaVersion.VERSION_17
    }
}
```

## Building Locally

Open the project in Android Studio and select **Build > Build Bundle(s) / APK(s) > Build APK(s)**.

Or build from the terminal:

```bash
gradle :app:assembleDebug
```

If the project includes the Gradle wrapper, use:

```bash
chmod +x gradlew
./gradlew :app:assembleDebug
```

The debug APK is generated at:

```text
app/build/outputs/apk/debug/app-debug.apk
```

## Building with GitHub Actions

The repository includes this workflow:

```text
.github/workflows/build-apk.yml
```

```yaml
name: Build Android APK

on:
  push:
    branches:
      - main
  pull_request:
  workflow_dispatch:

jobs:
  build:
    runs-on: ubuntu-latest

    steps:
      - name: Checkout repository
        uses: actions/checkout@v4

      - name: Set up Java 17
        uses: actions/setup-java@v4
        with:
          distribution: temurin
          java-version: '17'

      - name: Set up Android SDK
        uses: android-actions/setup-android@v3
        with:
          packages: >-
            platform-tools
            platforms;android-35
            build-tools;35.0.0

      - name: Set up Gradle
        uses: gradle/actions/setup-gradle@v4
        with:
          gradle-version: '8.9'

      - name: Build debug APK
        run: gradle :app:assembleDebug --no-daemon --stacktrace

      - name: Upload APK
        uses: actions/upload-artifact@v4
        with:
          name: url-reader-debug-apk
          path: app/build/outputs/apk/debug/app-debug.apk
          if-no-files-found: error
```

After pushing the project to GitHub, open the **Actions** tab, select **Build Android APK**, and download the `url-reader-debug-apk` artifact.

## Limitations

- JavaScript-generated content is not displayed.
- The app downloads the original HTML only and does not execute scripts.
- Images, CSS styling, and page layout are removed.
- Some pages may include navigation labels, cookie notices, or footer text.
- Login-protected pages and pages requiring cookies are not supported.
- Very large pages may take longer to download and convert.
- The app does not follow interactive links.
- Complex HTML may not convert perfectly into readable text.

## Troubleshooting

### The app says the URL file was created

Edit the generated `url.txt` file and reopen the app.

### The URL file is empty

Add one HTTPS URL on the first line.

### Only HTTPS URLs are allowed

Change the URL so it starts with:

```text
https://
```

### The app shows a network error

Check the internet connection and verify that the URL is correct and publicly accessible.

### The text looks messy

The page may use complex HTML or content generated by JavaScript. Try a simpler page or a page with server-rendered HTML.

### The URL file cannot be edited

Use a USB connection, Android Studio's Device Explorer, or a file manager that supports Android's restricted app folders.

## Privacy

The app does not collect analytics, store browsing history, or send data to third parties. It downloads only the URL stored in `url.txt`.

## License

This project is provided for personal and educational use. Add an open-source license such as MIT if you plan to publish or redistribute it.
