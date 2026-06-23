# Dataset Note

Notebook ini menggunakan dataset YOLO dengan dua kelas:

- `cheating`
- `normal`

## Path Dataset

Path dataset pada notebook:

```python
/content/drive/MyDrive/Cheating Detection/merged_cheating_dataset_fixed.zip
```

Jika dataset disimpan di folder lain, ubah bagian berikut pada notebook:

```python
ZIP_PATH = Path("/content/drive/MyDrive/Cheating Detection/merged_cheating_dataset_fixed.zip")
EXTRACT_DIR = Path("/content/cheating_dataset")
```

## Struktur Dataset yang Diharapkan

Dataset perlu memiliki struktur YOLO seperti berikut:

```text
dataset/
├── train/
│   ├── images/
│   └── labels/
├── valid/
│   ├── images/
│   └── labels/
├── test/
│   ├── images/
│   └── labels/
└── data.yaml
```

Isi `data.yaml`:

```yaml
train: train/images
val: valid/images
test: test/images
nc: 2
names:
  - cheating
  - normal
```

## Konversi BBox ke Segmentasi

Notebook memiliki fungsi untuk mengubah label bounding box YOLO:

```text
class x_center y_center width height
```

menjadi polygon segmentation:

```text
class x1 y1 x2 y1 x2 y2 x1 y2
```

Bagian ini berguna ketika dataset awal masih berupa deteksi bounding box, tetapi model yang digunakan adalah `yolov8n-seg.pt`.
