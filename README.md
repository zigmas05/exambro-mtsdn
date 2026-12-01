# CBT Exam Browser — MTSDN Exam (`laman.mtsdnexam.my.id`)

Aplikasi Exambro Android resmi untuk ujian sekolah `https://laman.mtsdnexam.my.id/`.

## Fitur Keamanan
1. **Gerbang Konfirmasi Masuk:** Siswa wajib mengetik kata **`Masuk`** sebelum dapat membuka portal login ujian.
2. **Gerbang Konfirmasi Keluar:** Tombol Back HP dikunci; untuk keluar dari aplikasi setelah ujian berakhir, siswa wajib menekan tombol **`KELUAR`** di kanan atas dan mengetik kata **`Selesai`**.
3. **Anti-Floating Window & Anti-Split Screen Level OS:** Menggunakan `android:resizeableActivity="false"`, `supportsPictureInPicture="false"`, *Screen Pinning (`startLockTask()`)*, serta pendeteksi kehilangan fokus jendela level OS (`onWindowFocusChanged`).
4. **Anti-Screenshot & Anti-Rekam Layar:** Menggunakan `WindowManager.LayoutParams.FLAG_SECURE`.
5. **Blokir Domain Luar & Copy-Paste:** Hanya mengizinkan domain `mtsdnexam.my.id` dan mematikan klik-tahan (*copy-paste*).

## Cara Mencetak File `.apk` Otomatis via GitHub Actions (Tanpa Android Studio)

1. Buat repository baru di akun GitHub Anda (misalnya bernama `exambro-mtsdn`, boleh *Private* atau *Public*).
2. Buka terminal / Git Bash di dalam folder **`exambro-android`** ini:
   ```bash
   cd e:/Dev/xampp/htdocs/cekhal/exambro-android
   git init
   git branch -M main
   git add .
   git commit -m "Initial commit Exambro MTSDN"
   git remote add origin https://github.com/USERNAME_GITHUB_ANDA/exambro-mtsdn.git
   git push -u origin main
   ```
3. Buka halaman repository GitHub Anda di browser -> klik tab **`Actions`** di bagian atas.
4. Tunggu sekitar **2 – 3 menit** sampai workflow **`Build Exambro APK`** berwarna centang hijau.
5. Klik judul proses build tersebut -> gulir ke bawah ke bagian **`Artifacts`** -> klik **`Exambro-MTSDN-APK`** untuk mengunduh file `.apk` siap pakai!

## Cara Mengganti Alamat Domain Ujian (Misal untuk Server ke-2)
Jika Anda ingin mencetak APK kedua untuk subdomain server lain (misal server Kelas 8), cukup ubah URL di file:
`app/src/main/res/values/strings.xml`
lalu lakukan `git commit` dan `git push` kembali.
