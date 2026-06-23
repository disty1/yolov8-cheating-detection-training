# Cheating Detection AI - Android TFLite

Android implementation of a YOLOv8-based cheating detection model for Edge AI deployment. This project runs inference directly on an Android device using TensorFlow Lite and CameraX.

## Project Overview

This application detects two classes in real time:

- `cheating`
- `normal`

The app uses the device camera, processes frames with a TensorFlow Lite model, draws detection results on top of the camera preview, tracks detected persons with unique IDs, and saves evidence images when cheating activity is detected.

## Main Features

- Real-time camera detection using CameraX
- YOLOv8 TensorFlow Lite model inference
- Bounding box overlay with class name and confidence score
- Cheating/normal status indicator
- Inference time display
- Unique person tracking
- Automatic image evidence saving for cheating detections
- Local on-device inference without server dependency

## Tech Stack

- Kotlin
- Android Studio
- CameraX
- TensorFlow Lite
- YOLOv8 exported to `.tflite`
- Gradle / Android Gradle Plugin

## Project Structure

```text
.
├── app/
│   ├── src/main/assets/
│   │   ├── best_yolov8n_seg_cheating_float32.tflite
│   │   └── labels.txt
│   ├── src/main/java/com/edgeai/cheatingdetection/
│   │   ├── MainActivity.kt
│   │   ├── Yolov8Detector.kt
│   │   ├── OverlayView1.kt
│   │   ├── UniquePersonTracker.kt
│   │   └── ImageSaver.kt
│   └── build.gradle
├── export_model.py
├── build.gradle
├── settings.gradle
├── gradle.properties
└── README.md
```

## Model Files

The TensorFlow Lite model is placed in:

```text
app/src/main/assets/best_yolov8n_seg_cheating_float32.tflite
```

The class labels are placed in:

```text
app/src/main/assets/labels.txt
```

Current labels:

```text
cheating
normal
```

## How to Run

1. Open this project in Android Studio.
2. Wait until Gradle sync is complete.
3. Connect an Android device or start an emulator with camera support.
4. Click **Run**.
5. Allow camera permission when the app asks for it.
6. The app will start real-time detection from the camera.

## Required Permissions

The app uses the following Android permissions:

```xml
<uses-permission android:name="android.permission.CAMERA" />
<uses-permission android:name="android.permission.WRITE_EXTERNAL_STORAGE" android:maxSdkVersion="28" />
```

Camera permission is required for real-time detection. Storage permission is only used for saving detection evidence on older Android versions.

## Build APK

To build a debug APK from Android Studio:

```text
Build > Build Bundle(s) / APK(s) > Build APK(s)
```

Or from terminal, if the Gradle wrapper is available:

```bash
./gradlew assembleDebug
```

The generated APK will be available in:

```text
app/build/outputs/apk/debug/
```

## Export YOLOv8 Model to TFLite

If you still have the original `.pt` model, you can export it with:

```bash
pip install ultralytics tensorflow
python export_model.py
```

After exporting, place the `.tflite` model inside:

```text
app/src/main/assets/
```

Make sure the filename matches the filename used in `MainActivity.kt`:

```kotlin
modelPath = "best_yolov8n_seg_cheating_float32.tflite"
```

## Notes for GitHub

The following files/folders are intentionally ignored and should not be uploaded to GitHub:

- `.gradle/`
- `.idea/`
- `app/build/`
- `local.properties`
- crash logs such as `hs_err_pid*.log`
- generated APK files

Generated APK files are better uploaded through GitHub Releases instead of being committed directly into the source repository.

## Academic Use

This project was developed as part of an Edge AI implementation for cheating detection. The system demonstrates how a trained YOLOv8 model can be converted to TensorFlow Lite and deployed into a mobile application for real-time inference.
