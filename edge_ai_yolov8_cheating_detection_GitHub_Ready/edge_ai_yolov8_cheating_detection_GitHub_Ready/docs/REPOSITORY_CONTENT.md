# Repository Content

Repository ini menggabungkan empat bagian project yang sebelumnya terpisah.

## 01_model_training

Berisi notebook training YOLOv8n-seg untuk deteksi kecurangan ujian.

Notebook utama:

```text
01_model_training/notebooks/model_yolov8_training_main_colab.ipynb
```

Notebook dokumentasi tambahan:

```text
01_model_training/notebooks/model_yolov8_training_documented_colab.ipynb
```

## 02_quantization_export

Berisi notebook export/quantization model untuk kebutuhan deployment.

```text
02_quantization_export/notebooks/yolov8_quantization_colab.ipynb
```

## 03_jetson_implementation

Berisi source code untuk menjalankan model pada NVIDIA Jetson.

File penting:

```text
realtime_cheating.py
camera.py
benchmark_cheating.py
test_camera.py
models/
benchmark_results/
```

## 04_android_tflite_app

Berisi project Android Kotlin untuk menjalankan model `.tflite` pada perangkat Android.

File penting:

```text
MainActivity.kt
Yolov8Detector.kt
OverlayView1.kt
UniquePersonTracker.kt
ImageSaver.kt
app/src/main/assets/best_yolov8n_seg_cheating_float32.tflite
```

## Kenapa Digabung?

Karena seluruh folder memiliki hubungan langsung dalam satu pipeline:

1. Model dibuat di notebook training.
2. Model dioptimasi lewat quantization/export.
3. Model diuji di Jetson sebagai edge device.
4. Model dijalankan juga pada aplikasi Android.

Dengan repository gabungan, project terlihat lebih kuat untuk laporan, portfolio, dan presentasi karena menunjukkan proses dari riset sampai implementasi nyata.
