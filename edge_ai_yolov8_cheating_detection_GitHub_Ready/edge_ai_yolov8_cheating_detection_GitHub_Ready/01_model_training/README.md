# YOLOv8 Cheating Detection Model Training

Repository ini berisi notebook training model **YOLOv8n-seg** untuk sistem deteksi kecurangan ujian berbasis **Edge AI**. Notebook dibuat untuk dijalankan di **Google Colab GPU** dan menghasilkan model `.pt` yang dapat digunakan untuk tahap deployment ke Jetson atau Android/TensorFlow Lite.

## Ringkasan Project

Project ini menggunakan YOLOv8 segmentation untuk mendeteksi dua kelas utama:

| Class ID | Label |
|---|---|
| 0 | cheating |
| 1 | normal |

Alur kerja utama:

1. Menyiapkan environment Google Colab GPU.
2. Mengambil dataset dari Google Drive.
3. Mengekstrak dataset YOLO.
4. Memvalidasi jumlah gambar dan label.
5. Mengonversi label bounding box ke polygon segmentation jika diperlukan.
6. Training model `yolov8n-seg.pt`.
7. Menyimpan model terbaik ke Google Drive.
8. Melakukan evaluasi pada test set.
9. Melakukan prediksi pada gambar baru.

## Struktur Repository

```text
.
├── notebooks/
│   └── model_yolov8_cheating_detection_training_colab.ipynb
├── docs/
│   ├── DATASET_NOTE.md
│   └── TRAINING_RESULTS.md
├── models/
│   └── .gitkeep
├── requirements.txt
├── .gitignore
├── LICENSE_NOTE.md
└── README.md
```

## Dataset

Dataset tidak dimasukkan langsung ke repository karena ukurannya biasanya besar dan path dataset pada notebook mengambil file dari Google Drive.

Path dataset yang digunakan di notebook:

```python
/content/drive/MyDrive/Cheating Detection/merged_cheating_dataset_fixed.zip
```

Sesuaikan path tersebut jika lokasi dataset di Google Drive berbeda.

## Konfigurasi Training

Konfigurasi utama pada notebook:

```python
MODEL_BASE = "yolov8n-seg.pt"
EPOCHS = 100
IMG_SIZE = 640
BATCH = 8
PATIENCE = 20
optimizer = "AdamW"
lr0 = 0.001
cos_lr = True
close_mosaic = 10
```

## Hasil Validasi dari Notebook

Berdasarkan output notebook yang diunggah, model divalidasi pada test set dengan ringkasan berikut:

| Metric | All Classes | Cheating | Normal |
|---|---:|---:|---:|
| Box Precision | 0.858 | 0.855 | 0.862 |
| Box Recall | 0.793 | 0.779 | 0.806 |
| Box mAP50 | 0.785 | 0.761 | 0.809 |
| Box mAP50-95 | 0.624 | 0.589 | 0.658 |
| Mask Precision | 0.815 | 0.798 | 0.832 |
| Mask Recall | 0.749 | 0.724 | 0.773 |
| Mask mAP50 | 0.732 | 0.693 | 0.772 |
| Mask mAP50-95 | 0.459 | 0.408 | 0.510 |

Dataset pada notebook memiliki jumlah data:

| Split | Images | Labels |
|---|---:|---:|
| Train | 982 | 982 |
| Valid | 190 | 190 |
| Test | 94 | 94 |

Setelah proses pembersihan/konversi segmentation:

- Total images: 1266
- Total labels: 35626
- BBox converted to polygon: 2632
- Existing polygon labels kept: 33063
- Duplicate labels removed: 69
- Skipped labels: 0

## Output Model

Notebook menyimpan model ke Google Drive pada path:

```python
/content/drive/MyDrive/YOLO_CHEATING_DETECTION/hasil_yolov8_seg_final
```

File model yang dihasilkan:

```text
best_yolov8n_seg_cheating.pt
last_yolov8n_seg_cheating.pt
results.csv
```

Model `.pt` tidak dimasukkan ke repository ini. Simpan model di Google Drive, GitHub Release, atau Git LFS jika ingin dipublikasikan.

## Cara Menjalankan

1. Buka notebook di Google Colab.
2. Aktifkan GPU:
   - `Runtime`
   - `Change runtime type`
   - pilih `T4 GPU` atau GPU lain yang tersedia.
3. Upload dataset ZIP ke Google Drive.
4. Sesuaikan `ZIP_PATH` pada notebook.
5. Jalankan cell dari atas sampai bawah.
6. Setelah training selesai, ambil model dari folder output Google Drive.

## Kebutuhan Library

Install dependency:

```bash
pip install -r requirements.txt
```

Untuk Colab, notebook sudah memiliki cell:

```python
!pip install -U ultralytics
```

## Keterkaitan dengan Edge AI

Repository ini adalah tahap **training model**. Untuk implementasi Edge AI, model hasil training dapat digunakan pada:

- NVIDIA Jetson
- Android TensorFlow Lite
- ONNX Runtime
- TensorRT
- Web inference pipeline

## Author

Bella Adisty  
Informatics Student  
Project: YOLOv8 Cheating Detection for Edge AI
