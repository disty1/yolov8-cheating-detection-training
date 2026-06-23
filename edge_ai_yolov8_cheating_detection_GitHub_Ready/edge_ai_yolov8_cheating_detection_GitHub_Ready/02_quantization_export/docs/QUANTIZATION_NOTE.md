# Quantization Note

Quantization adalah proses mengubah representasi bobot dan operasi model dari presisi tinggi, seperti FP32, menjadi presisi yang lebih rendah, seperti FP16 atau INT8.

Dalam project ini, quantization digunakan untuk membuat model YOLOv8n-seg lebih ringan dan lebih siap dijalankan pada perangkat edge.

## Jenis Export yang Digunakan

### FP32

FP32 adalah format default model. Akurasinya biasanya paling stabil, tetapi ukuran model dan kebutuhan komputasinya lebih besar.

### FP16

FP16 menggunakan presisi setengah dari FP32. Format ini biasanya lebih ringan dan lebih cepat pada GPU yang mendukung operasi half precision.

### INT8

INT8 menggunakan bilangan integer 8-bit. Format ini sangat ringan dan cocok untuk deployment edge, tetapi membutuhkan calibration data agar penurunan akurasi tetap kecil.

## Post-Training Quantization

Notebook ini menggunakan pendekatan PTQ atau Post-Training Quantization, yaitu quantization setelah model selesai dilatih. Artinya, model tidak perlu dilatih ulang dari awal.

## Calibration Data

Calibration data sebaiknya berasal dari gambar validasi yang mirip dengan kondisi nyata saat model digunakan. Untuk sistem cheating detection, calibration data yang ideal adalah frame atau gambar dari suasana ujian yang memuat kelas `cheating` dan `normal`.

Jika calibration data menggunakan gambar random, hasil pengukuran hanya cocok untuk percobaan teknis awal dan belum cukup kuat untuk klaim performa final.

## Metrik yang Dibandingkan

Notebook membandingkan beberapa aspek berikut:

- Ukuran file model.
- Rata-rata waktu inference per gambar.
- Rata-rata confidence score.
- Persentase penghematan ukuran model.
- Speedup inference.
- Perubahan confidence setelah quantization.

## Catatan untuk Laporan

Bagian ini dapat ditulis sebagai optimasi model untuk edge deployment. Penjelasannya bisa menekankan bahwa quantization dilakukan agar model YOLOv8 lebih efisien saat dijalankan pada perangkat dengan sumber daya terbatas.
