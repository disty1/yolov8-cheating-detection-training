import os
import shutil
import sys

# Skrip ini mengotomatiskan ekspor dan penempatan model .tflite ke folder aset Android.
# Jalankan perintah: pip install ultralytics tensorflow

def main():
    print("=" * 60)
    print("SKRIP EKSPOR MODEL YOLOv8 KE TENSORFLOW LITE (.TFLITE)")
    print("=" * 60)
    
    pt_model_name = "yolov8n.pt"  # Ganti jika berkas Anda memiliki nama lain (misal: "best.pt")
    
    if not os.path.exists(pt_model_name):
        print(f"\n[ERR] Berkas '{pt_model_name}' tidak ditemukan di folder aktif ini.")
        print(f"Harap letakkan berkas PyTorch '{pt_model_name}' Anda di direktori ini:")
        print(f"      {os.getcwd()}")
        print("\nSetelah itu, jalankan skrip ini kembali.")
        input("\nTekan Enter untuk keluar...")
        sys.exit(1)
        
    try:
        from ultralytics import YOLO
    except ImportError:
        print("\n[ERR] Pustaka 'ultralytics' belum terinstall.")
        print("Silakan install terlebih dahulu dengan mengetik perintah berikut di command prompt:")
        print("   pip install ultralytics tensorflow")
        input("\nTekan Enter untuk keluar...")
        sys.exit(1)

    print(f"\n[1/3] Memuat model PyTorch: {pt_model_name}...")
    try:
        model = YOLO(pt_model_name)
    except Exception as e:
        print(f"Gagal memuat model: {e}")
        input("\nTekan Enter untuk keluar...")
        sys.exit(1)

    print("\n[2/3] Memulai proses ekspor ke TFLite (Float32)...")
    print("Catatan: Ini mungkin memakan waktu beberapa menit tergantung performa PC Anda.")
    
    try:
        # Ekspor model. Menggunakan imgsz=640 untuk kecocokan performa terbaik
        model.export(format="tflite", imgsz=640)
    except Exception as e:
        print(f"Gagal melakukan ekspor model: {e}")
        input("\nTekan Enter untuk keluar...")
        sys.exit(1)

    # Menentukan letak hasil ekspor YOLOv8 default
    # YOLOv8 menyimpan di subfolder: {model_name}_saved_model/{model_name}_float32.tflite
    expected_dir = pt_model_name.replace(".pt", "_saved_model")
    expected_file = os.path.join(expected_dir, pt_model_name.replace(".pt", "_float32.tflite"))
    
    target_dir = os.path.join("app", "src", "main", "assets")
    target_file = os.path.join(target_dir, "yolov8n_float32.tflite")

    print(f"\n[3/3] Memindahkan berkas hasil ekspor ke aset aplikasi Android...")

    if os.path.exists(expected_file):
        os.makedirs(target_dir, exist_ok=True)
        shutil.copy2(expected_file, target_file)
        print("\n" + "#" * 50)
        print("SUKSES: Model berhasil diekspor dan dipindahkan!")
        print(f"Sumber: {expected_file}")
        print(f"Tujuan: {target_file}")
        print("#" * 50 + "\n")
    else:
        # Mencari alternatif jika file disimpan di root
        alternative_file = pt_model_name.replace(".pt", ".tflite")
        if os.path.exists(alternative_file):
            os.makedirs(target_dir, exist_ok=True)
            shutil.copy2(alternative_file, target_file)
            print(f"\nSUKSES: Dipindahkan dari {alternative_file} ke {target_file}\n")
        else:
            print("\n[PERINGATAN] Ekspor selesai tetapi file tidak ditemukan di lokasi standar.")
            print(f"Silakan cari file .tflite Anda secara manual dan salin ke:")
            print(f"      {target_file}")

    input("Selesai. Tekan Enter untuk keluar...")

if __name__ == "__main__":
    main()
