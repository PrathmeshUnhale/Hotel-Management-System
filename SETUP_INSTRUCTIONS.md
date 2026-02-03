# Firebase Migration Setup Instructions

## Fixing Dependency Issues and Setting Up Firebase

Follow these steps to resolve the dependency issues in the project and properly set up Firebase migration:

### 1. Java and Android SDK Setup

Make sure you have Java Development Kit (JDK) installed and properly configured:

1. Download and install JDK 8 or 11 from Oracle or use OpenJDK
2. Set JAVA_HOME environment variable:
   - Windows: Create a system environment variable named `JAVA_HOME` pointing to your JDK installation folder (e.g., `C:\Program Files\Java\jdk-11`)
   - Add `%JAVA_HOME%\bin` to your PATH environment variable

### 2. Import Project in Android Studio

1. Open Android Studio
2. Choose "Open an Existing Project" and select the HotelManagement2 folder
3. Let Android Studio sync the project and download necessary dependencies
4. If prompted to update Gradle or any plugins, follow the prompts

### 3. Fixing Kotlin Dependency Conflicts

If you encounter errors about duplicate Kotlin classes:

```
Duplicate class kotlin.collections.jdk8.CollectionsJDK8Kt found in modules...
```

This is fixed in the app's build.gradle file by:

1. Adding a resolution strategy to force all Kotlin dependencies to use the same version
2. Excluding conflicting older Kotlin libraries

The fix is already included in the build.gradle file, but if you need to apply it manually:

```gradle
configurations.all {
    resolutionStrategy {
        // Force all Kotlin dependencies to use the same version
        force "org.jetbrains.kotlin:kotlin-stdlib:1.8.22"
        force "org.jetbrains.kotlin:kotlin-stdlib-jdk7:1.8.22"
        force "org.jetbrains.kotlin:kotlin-stdlib-jdk8:1.8.22"
        
        // Exclude older versions that cause conflicts
        exclude group: 'org.jetbrains.kotlin', module: 'kotlin-stdlib-jdk7'
        exclude group: 'org.jetbrains.kotlin', module: 'kotlin-stdlib-jdk8'
    }
}
```

### 4. Firebase Setup

1. Verify your `google-services.json` file is properly placed in the app directory
2. If you need to regenerate this file:
   - Go to the [Firebase Console](https://console.firebase.google.com/)
   - Select your project (or create a new one)
   - Add an Android app with the package name: `com.example.hotelmanagement`
   - Download the generated `google-services.json` file
   - Place it in the `app` directory of your project

### 5. Fix Dependency Issues

The project's build.gradle files have been updated to fix dependency issues. If you're still experiencing problems:

1. Open Android Studio's File > Settings > Build, Execution, Deployment > Build Tools > Gradle
2. Make sure you're using a compatible Gradle version (recommended: Gradle 7.5+)
3. Ensure "Gradle JDK" is set to the same JDK version you installed

If specific dependencies are failing to resolve:

1. Open Android Studio's "Gradle" panel (usually on the right side)
2. Run the "clean" task followed by "build"
3. Check the error logs for specific dependency issues

### 6. Running the Migration

Once your build is successful:

1. Launch the app
2. Navigate to the Admin panel
3. Click on "Migrate to Firebase"
4. The app will test the Firebase connection and then allow you to start the migration
5. Monitor the progress of the migration

### Common Issues and Solutions

#### Firebase Initialization Issues

If Firebase fails to initialize:

```java
// Ensure this code is in your HotelApplication.java
try {
    if (FirebaseApp.getApps(this).isEmpty()) {
        FirebaseApp.initializeApp(this);
    }
    FirebaseDatabase.getInstance().setPersistenceEnabled(true);
} catch (Exception e) {
    Log.e(TAG, "Error initializing Firebase", e);
}
```

#### Persistence Already Enabled Error

If you see an error about persistence already being enabled:

1. Make sure you're only calling `setPersistenceEnabled(true)` once in your entire app
2. This should only be in the Application class (`HotelApplication.java`)
3. Remove any other instances of this call

#### Connection Issues

If the app cannot connect to Firebase:

1. Verify your internet connection
2. Check the Firebase console to ensure your project is active
3. Verify your `google-services.json` file contains the correct project information
4. Confirm that you've added all necessary dependencies in your app's build.gradle

### Firebase Data Structure

After migration, your data will be structured in Firebase Realtime Database as follows:

- `/users` - User account information
- `/rooms` - Room details
- `/reservations` - Reservation records
- `/staff` - Staff information
- `/menu` - Menu items
- `/leave_requests` - Leave request records

You can view and manage this data from the Firebase Console. 