# Project Flow - Edge AI YOLOv8 Cheating Detection

Dokumen ini menjelaskan hubungan antar-folder dalam repository.

## 1. Model Training

Folder: `01_model_training/`

Tahapan utama:

1. Mount Google Drive di Google Colab.
2. Ambil dataset ZIP dari Google Drive.
3. Extract dataset.
4. Cek struktur dataset: `train`, `valid`, dan `test`.
5. Cek isi `data.yaml`.
6. Visualisasi sample dataset.
7. Konversi label YOLO bbox menjadi segmentation polygon.
8. Training model `yolov8n-seg.pt`.
9. Simpan `best.pt`, `last.pt`, dan `results.csv` ke Google Drive.
10. Validasi test set.
11. Prediksi gambar baru.

Ringkasan data dari notebook utama:

| Bagian | Jumlah |
|---|---:|
| Train images | 982 |
| Valid images | 190 |
| Test images | 94 |
| Total images setelah segmentation fix | 1266 |
| Total labels | 35626 |
| BBox dikonversi ke polygon | 2632 |
| Polygon dipertahankan | 33063 |
| Duplicate label dihapus | 69 |

Konfigurasi training utama:

| Parameter | Nilai |
|---|---|
| Model base | `yolov8n-seg.pt` |
| Epochs | 100 |
| Image size | 640 |
| Batch | 8 |
| Optimizer | AdamW |
| Learning rate | 0.001 |
| Scheduler | Cosine LR |
| Patience | 20 |
| Close mosaic | 10 |

## 2. Quantization / Export

Folder: `02_quantization_export/`

Tahap ini digunakan untuk membuat model yang lebih ringan agar bisa dijalankan di perangkat edge. Notebook quantization mendukung proses export dan pengujian ukuran/inference model.

Target format:

- PyTorch `.pt`
- ONNX `.onnx`
- FP16
- INT8
- TensorFlow Lite `.tflite` untuk Android

## 3. Jetson Implementation

Folder: `03_jetson_implementation/`

Tahap ini berisi implementasi inference model pada NVIDIA Jetson. Isi penting:

- `realtime_cheating.py` untuk realtime camera detection.
- `camera.py` untuk akses kamera.
- `benchmark_cheating.py` untuk pengujian performa.
- `models/` untuk model yang dipakai saat inference.
- `benchmark_results/` untuk hasil benchmark.

## 4. Android TFLite App

Folder: `04_android_tflite_app/`

Tahap ini adalah implementasi model ke aplikasi Android. Isi penting:

- `MainActivity.kt`
- `Yolov8Detector.kt`
- `OverlayView1.kt`
- `UniquePersonTracker.kt`
- `ImageSaver.kt`
- `best_yolov8n_seg_cheating_float32.tflite`
- `labels.txt`

Aplikasi menggunakan kamera perangkat Android, menjalankan inference TFLite, menampilkan overlay hasil deteksi, menghitung orang unik, dan menyimpan evidence image.

## Kesimpulan Alur

Repository ini bukan beberapa project terpisah, tetapi satu pipeline lengkap:

```text
Dataset → Training YOLOv8 → Evaluasi → Quantization → Jetson Deployment → Android Deployment
```
