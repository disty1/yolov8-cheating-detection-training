# APK Build Note

The original uploaded ZIP contained generated Android build output and a debug APK inside `app/build/`.

For a clean GitHub repository, generated build folders and APK files are not included in this package. To generate the APK again, open the project in Android Studio and use:

```text
Build > Build Bundle(s) / APK(s) > Build APK(s)
```

or run:

```bash
./gradlew assembleDebug
```

Then upload the APK to GitHub Releases if you want other people to download the app.
