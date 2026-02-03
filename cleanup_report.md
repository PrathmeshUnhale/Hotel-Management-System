# Project Cleanup Report

## Files Removed

The following files were removed from the project as they were determined to be unused or redundant:

### Java Activity Files
- `app/src/main/java/com/example/hotelmanagement/activities/MainActivity.java` - Outdated login activity
- `app/src/main/java/com/example/hotelmanagement/activities/MainActivity2.java` - Outdated registration activity
- `app/src/main/java/com/example/hotelmanagement/activities/AllBillsActivity.java` - Commented out in manifest to prevent crashes

### Layout XML Files
- `app/src/main/res/layout/activity_main.xml` - Layout for the removed MainActivity
- `app/src/main/res/layout/activity_main2.xml` - Layout for the removed MainActivity2
- `app/src/main/res/layout/activity_all_bills.xml` - Layout for the removed AllBillsActivity

### Manifest Changes
- Removed entries for MainActivity and MainActivity2 from AndroidManifest.xml
- AllBillsActivity was already commented out in the manifest

## Rationale for Removal

1. **MainActivity and MainActivity2**: These activities appear to be old login/registration screens that have been replaced by newer implementations. They weren't referenced by any other parts of the active codebase.

2. **AllBillsActivity**: This activity was already commented out in the manifest with the note "Temporarily commented out to prevent crashes", indicating it was causing issues and not in active use.

## Benefits of Cleanup

- Reduced APK size
- Reduced compile time
- Easier code navigation
- Removed potential sources of crashes
- Cleaner project structure

The application's functionality should remain unchanged as these files were not actively used in the current application flow. 