# Edge AI YOLOv8 Cheating Detection

Repository ini berisi satu kesatuan proyek **deteksi kecurangan ujian berbasis YOLOv8 pada komputasi tepi (Edge AI)**. Alur project dimulai dari training model di Google Colab, quantization/export model, implementasi ke NVIDIA Jetson, sampai implementasi ke aplikasi Android menggunakan TensorFlow Lite.

## Struktur Repository

```text
edge_ai_yolov8_cheating_detection/
├── 01_model_training/
│   ├── notebooks/
│   │   ├── model_yolov8_training_main_colab.ipynb
│   │   └── model_yolov8_training_documented_colab.ipynb
│   └── docs/
├── 02_quantization_export/
│   ├── notebooks/yolov8_quantization_colab.ipynb
│   └── docs/QUANTIZATION_NOTE.md
├── 03_jetson_implementation/
│   ├── models/
│   ├── benchmark_results/
│   ├── realtime_cheating.py
│   ├── camera.py
│   ├── benchmark_cheating.py
│   └── test_camera.py
├── 04_android_tflite_app/
│   ├── app/
│   ├── gradle/
│   ├── build.gradle
│   └── settings.gradle
└── docs/
    ├── PROJECT_FLOW.md
    ├── GITHUB_UPLOAD_GUIDE.md
    └── REPOSITORY_CONTENT.md
```

## Alur Project

1. **Training model YOLOv8n-seg**  
   Notebook training berada di `01_model_training/notebooks/`. Notebook ini memuat proses persiapan dataset, konversi label bounding box menjadi segmentation polygon, training model, validasi test set, dan prediksi gambar baru.

2. **Quantization dan export model**  
   Notebook quantization berada di `02_quantization_export/notebooks/`. Bagian ini digunakan untuk export model ke format ONNX, FP16, dan INT8 agar lebih ringan untuk perangkat edge.

3. **Implementasi ke NVIDIA Jetson**  
   Folder `03_jetson_implementation/` berisi script inference gambar, realtime camera detection, benchmark model, dan file model ONNX/PT yang digunakan untuk pengujian di Jetson.

4. **Implementasi ke Android**  
   Folder `04_android_tflite_app/` berisi project Android Kotlin dengan TensorFlow Lite, CameraX, overlay bounding box, tracking orang unik, dan penyimpanan evidence image.

## Ringkasan Teknis

- Model dasar: YOLOv8n-seg
- Kelas deteksi: `cheating` dan `normal`
- Dataset training pada notebook utama: train 982 gambar, valid 190 gambar, test 94 gambar
- Total data setelah proses segmentation fix: 1266 gambar
- Total label yang diproses: 35626 label
- Training utama: 100 epochs, image size 640, batch 8, optimizer AdamW
- Deployment target: Google Colab, NVIDIA Jetson, Android TensorFlow Lite

## Catatan Repository

Repository ini dibuat sebagai dokumentasi end-to-end project Edge AI. File hasil build, cache, dan output sementara tidak perlu diupload ke GitHub. Model deployment yang memang dibutuhkan oleh Jetson dan Android tetap disertakan selama ukurannya masih aman untuk GitHub.

## Cara Menjalankan Singkat

### 1. Training di Google Colab

Buka:

```text
01_model_training/notebooks/model_yolov8_training_main_colab.ipynb
```

Lalu jalankan cell dari atas sampai bawah. Pastikan dataset ZIP berada di Google Drive sesuai path yang digunakan pada notebook.

### 2. Quantization

Buka:

```text
02_quantization_export/notebooks/yolov8_quantization_colab.ipynb
```

Gunakan model `.pt` hasil training, lalu export ke ONNX/FP16/INT8 sesuai kebutuhan deployment.

### 3. Jetson

Masuk ke folder:

```bash
cd 03_jetson_implementation
pip install -r requirements.txt
python realtime_cheating.py
```

### 4. Android

Buka folder berikut di Android Studio:

```text
04_android_tflite_app
```

Pastikan model `.tflite` berada di:

```text
app/src/main/assets/
```

## Status

Project ini sudah disusun sebagai satu repository besar agar alurnya terlihat lengkap dari training sampai deployment.
