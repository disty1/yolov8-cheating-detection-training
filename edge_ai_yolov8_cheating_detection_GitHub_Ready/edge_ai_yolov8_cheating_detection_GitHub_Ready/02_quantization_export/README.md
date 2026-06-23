# YOLOv8n-seg Quantization for Edge AI

Repository ini berisi notebook Google Colab untuk melakukan **export dan quantization model YOLOv8n-seg** dari file `.pt` ke format yang lebih ringan untuk kebutuhan implementasi Edge AI, seperti Jetson atau aplikasi Android/TensorFlow Lite workflow.

Project ini merupakan bagian dari implementasi sistem deteksi kecurangan ujian berbasis YOLOv8 pada perangkat edge.

## Isi Repository

```text
.
├── notebooks/
│   └── yolov8_quantization_colab.ipynb
├── docs/
│   └── QUANTIZATION_NOTE.md
├── requirements.txt
├── .gitignore
├── LICENSE_NOTE.md
└── README.md
```

## Fitur Notebook

Notebook `yolov8_quantization_colab.ipynb` berisi alur berikut:

1. Mengecek file model `best.pt`.
2. Load model YOLOv8 menggunakan Ultralytics.
3. Export model ke format ONNX FP32.
4. Export model ke ONNX FP16.
5. Quantization model menggunakan metode PTQ / Post-Training Quantization.
6. Export model INT8.
7. Membandingkan ukuran file sebelum dan sesudah quantization.
8. Mengukur waktu inference dan confidence score sebelum dan sesudah quantization.
9. Download hasil model terkuantisasi.

## File Model yang Dibutuhkan

Notebook ini tidak menyertakan file model `.pt`. Saat menjalankan notebook di Google Colab, upload model hasil training YOLOv8 kamu, misalnya:

```text
best.pt
```

atau file `.zip` yang berisi model `.pt`.

## Cara Menjalankan di Google Colab

1. Buka file:

```text
notebooks/yolov8_quantization_colab.ipynb
```

2. Jalankan cell dari atas ke bawah.
3. Saat diminta upload model, upload file `best.pt` atau ZIP berisi model `.pt`.
4. Pilih konfigurasi export pada bagian berikut:

```python
EXPORT_FORMAT = "onnx"    # "onnx" | "tflite" | "engine"
QUANTIZATION  = "int8"    # "int8" | "fp16"
IMGSZ         = 640
```

5. Jalankan proses export/quantization.
6. Download file hasil export, misalnya:

```text
best.onnx
best_int8.onnx
```

## Catatan Calibration Data

Untuk hasil quantization INT8 yang lebih baik, sebaiknya gunakan gambar validasi asli dari dataset cheating detection, bukan gambar random. Calibration data yang sesuai domain akan membantu model INT8 mempertahankan kualitas prediksi setelah ukuran model dikurangi.

## Kegunaan untuk Edge AI

Quantization berguna untuk:

- Mengurangi ukuran model.
- Mempercepat inference pada perangkat edge.
- Membuat model lebih ringan untuk Jetson, Android, atau deployment real-time.
- Membandingkan model FP32, FP16, dan INT8 sebelum implementasi akhir.

## Rekomendasi Penggunaan

Untuk laporan/proyek akhir, hasil dari notebook ini bisa dijelaskan pada bagian:

- Optimasi model YOLOv8.
- Konversi model ke ONNX.
- Quantization model.
- Evaluasi ukuran model.
- Evaluasi kecepatan inference.
- Implementasi Edge AI.

## Status

Repository ini difokuskan pada tahap **model optimization dan quantization**, bukan training dataset dari awal.
