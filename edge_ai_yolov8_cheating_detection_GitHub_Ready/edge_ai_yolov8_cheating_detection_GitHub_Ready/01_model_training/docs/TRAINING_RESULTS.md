# Training Results

Ringkasan ini diambil dari output notebook `Model_Yolon8 (1)(3).ipynb` yang diunggah.

## Dataset Count

| Split | Images | Labels |
|---|---:|---:|
| Train | 982 | 982 |
| Valid | 190 | 190 |
| Test | 94 | 94 |

## Clean Segmentation Dataset

Setelah proses konversi dan pembersihan label:

| Item | Value |
|---|---:|
| Total images | 1266 |
| Total labels | 35626 |
| BBox converted to polygon | 2632 |
| Polygon labels kept | 33063 |
| Duplicate labels removed | 69 |
| Skipped labels | 0 |

## Training Setup

| Parameter | Value |
|---|---|
| Base model | `yolov8n-seg.pt` |
| Epochs | 100 |
| Image size | 640 |
| Batch | 8 |
| Patience | 20 |
| Optimizer | AdamW |
| Learning rate | 0.001 |
| Scheduler | Cosine LR |
| Close mosaic | 10 |
| GPU output | Tesla T4 |

## Test Set Evaluation

| Class | Images | Instances | Box P | Box R | Box mAP50 | Box mAP50-95 | Mask P | Mask R | Mask mAP50 | Mask mAP50-95 |
|---|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| all | 94 | 2607 | 0.858 | 0.793 | 0.785 | 0.624 | 0.815 | 0.749 | 0.732 | 0.459 |
| cheating | 71 | 793 | 0.855 | 0.779 | 0.761 | 0.589 | 0.798 | 0.724 | 0.693 | 0.408 |
| normal | 92 | 1814 | 0.862 | 0.806 | 0.809 | 0.658 | 0.832 | 0.773 | 0.772 | 0.510 |

## Output Model

Model disimpan ke:

```text
/content/drive/MyDrive/YOLO_CHEATING_DETECTION/hasil_yolov8_seg_final
```

File output:

```text
best_yolov8n_seg_cheating.pt
last_yolov8n_seg_cheating.pt
results.csv
```

## Catatan

Cell terakhir pada notebook menunjukkan folder model tidak ditemukan pada sesi Colab yang berbeda. Hal ini biasanya terjadi karena:

1. Google Drive belum di-mount ulang.
2. Path folder berubah.
3. Runtime Colab reconnect dan variabel/path perlu dijalankan ulang.
4. Model tersimpan pada folder lain.

Solusi: jalankan ulang cell mount Drive, cek path dengan `rglob("*.pt")`, lalu sesuaikan `MODEL_PATH`.
