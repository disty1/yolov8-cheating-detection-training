# GitHub Upload Guide

Gunakan panduan ini untuk upload repository gabungan ke GitHub.

## Rekomendasi Nama Repository

```text
edge-ai-yolov8-cheating-detection
```

## Deskripsi Repository

```text
End-to-end Edge AI cheating detection project using YOLOv8n-seg, including model training, quantization/export, NVIDIA Jetson deployment, and Android TensorFlow Lite implementation.
```

## Pengaturan Saat Membuat Repository

- Visibility: pilih `Private` dulu jika masih untuk tugas akhir/laporan kampus.
- Add README: `Off`, karena README sudah disediakan.
- Add .gitignore: `Off`, karena `.gitignore` sudah disediakan.
- Add license: `Off` dulu. Jika nanti public, bisa tambahkan MIT License.

## Upload Lewat Browser GitHub

1. Extract file ZIP GitHub-ready.
2. Buka folder hasil extract.
3. Buat repository baru di GitHub.
4. Klik `uploading an existing file`.
5. Drag seluruh isi folder hasil extract, bukan file ZIP-nya.
6. Commit message:

```text
Initial commit: end-to-end YOLOv8 Edge AI cheating detection
```

7. Klik `Commit changes`.

## Upload Lewat Git Bash

```bash
git init
git add .
git commit -m "Initial commit: end-to-end YOLOv8 Edge AI cheating detection"
git branch -M main
git remote add origin https://github.com/USERNAME/edge-ai-yolov8-cheating-detection.git
git push -u origin main
```

Ganti `USERNAME` dengan username GitHub kamu.

## Catatan File Besar

Model deployment yang dipakai di Jetson dan Android masih disertakan karena ukurannya masih aman. Namun folder cache, hasil build Android, `.gradle`, `.idea`, `runs`, dan output training tidak perlu diupload.
