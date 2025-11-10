# YouTube Investment Analyzer - Build Guide

## Prerequisites

1. **Android Studio**: Arctic Fox (2020.3.1) or later
2. **JDK**: Version 17 or higher
3. **Android SDK**: API level 34
4. **Gradle**: Version 8.0 or higher (included with project)

## Build Instructions

### 1. Setup API Keys

The `local.properties` file already contains API keys. If you need to update them:

```properties
GEMINI_API_KEY=your_gemini_api_key_here
YOUTUBE_API_KEY=your_youtube_api_key_here
```

### 2. Build Options

#### Option A: Using Android Studio (Recommended)

1. Open Android Studio
2. Click **File → Open** and select the project folder
3. Wait for Gradle sync to complete
4. Click **Build → Build Bundle(s) / APK(s) → Build APK(s)**
5. The APK will be generated at: `app/build/outputs/apk/debug/app-debug.apk`

#### Option B: Using Command Line (Windows)

```batch
# Run the build script
build_debug.bat

# Or manually:
gradlew.bat clean
gradlew.bat assembleDebug
```

#### Option C: Using Command Line (Mac/Linux)

```bash
# Make gradlew executable
chmod +x gradlew

# Build
./gradlew clean
./gradlew assembleDebug
```

### 3. Build Variants

- **Debug**: Development build with debugging enabled
  - Command: `gradlew assembleDebug`
  - APK: `app-debug.apk`
  
- **Release**: Production build (requires signing)
  - Command: `gradlew assembleRelease`
  - APK: `app-release.apk`

## Common Build Issues & Solutions

### Issue 1: SDK Location Not Found
**Solution**: Ensure `local.properties` contains:
```properties
sdk.dir=C:\\Users\\[YourUsername]\\AppData\\Local\\Android\\Sdk
```

### Issue 2: API Keys Missing
**Solution**: Add your API keys to `local.properties`

### Issue 3: Gradle Sync Failed
**Solution**: 
1. File → Invalidate Caches and Restart
2. Update Gradle wrapper: `gradlew wrapper --gradle-version=8.0`

### Issue 4: Out of Memory Error
**Solution**: Add to `gradle.properties`:
```properties
org.gradle.jvmargs=-Xmx4096m -XX:MaxPermSize=1024m
```

### Issue 5: Dependency Resolution Failed
**Solution**: 
1. Check internet connection
2. Try offline mode: `gradlew assembleDebug --offline`
3. Clear cache: `gradlew clean build --refresh-dependencies`

## Project Structure

```
YouTubeInvestmentAnalyzer/
├── app/                       # Main application module
│   ├── src/
│   │   ├── main/             # Main source code
│   │   │   ├── java/         # Kotlin source files
│   │   │   └── res/          # Resources
│   │   └── test/             # Unit tests
│   └── build.gradle.kts      # App module build configuration
├── gradle/                    # Gradle wrapper files
├── build.gradle.kts          # Project-level build configuration
├── settings.gradle.kts       # Project settings
├── local.properties          # Local configuration (API keys)
└── gradle.properties         # Gradle properties
```

## Testing the Build

### 1. Install on Device/Emulator

```bash
# Install debug APK
adb install app/build/outputs/apk/debug/app-debug.apk

# Or with Android Studio
# Run → Run 'app' (Shift+F10)
```

### 2. Run Unit Tests

```bash
gradlew test
```

### 3. Run Instrumented Tests

```bash
gradlew connectedAndroidTest
```

## Features Checklist

After building, verify these features work:

- [ ] App launches without crashes
- [ ] Bottom navigation works
- [ ] Home screen displays correctly
- [ ] Market data updates (simulated)
- [ ] Channel search and add functionality
- [ ] Video analysis (requires valid YouTube URL)
- [ ] Portfolio management
- [ ] Settings save properly
- [ ] Background sync (WorkManager)
- [ ] Notifications enabled

## APK Output

After successful build, find your APK at:
```
app/build/outputs/apk/debug/app-debug.apk
```

Size: ~15-20 MB (debug build)

## Release Build

For production release:

1. Create signing key:
```bash
keytool -genkey -v -keystore release-key.jks -keyalg RSA -keysize 2048 -validity 10000 -alias my-alias
```

2. Configure signing in `app/build.gradle.kts`:
```kotlin
android {
    signingConfigs {
        create("release") {
            storeFile = file("path/to/release-key.jks")
            storePassword = "password"
            keyAlias = "my-alias"
            keyPassword = "password"
        }
    }
    buildTypes {
        release {
            signingConfig = signingConfigs.getByName("release")
        }
    }
}
```

3. Build release APK:
```bash
gradlew assembleRelease
```

## Support

If you encounter issues:
1. Check the error messages in the build output
2. Review the logcat for runtime errors
3. Ensure all prerequisites are installed
4. Verify API keys are valid

## Version Information

- App Version: 1.0.0
- Min SDK: 26 (Android 8.0)
- Target SDK: 34 (Android 14)
- Compile SDK: 34