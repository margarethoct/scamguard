# Instalasi ScamGuard

## Memasang APK distribusi

Gunakan `ScamGuard-release.apk` dari folder `ScamGuard-Distribution` di Android 8.0 atau lebih baru. Cocokkan SHA-256 dengan file checksum, buka APK, lalu izinkan pemasangan untuk aplikasi yang membuka file bila Android meminta. Setelah terpasang, buka ScamGuard. Pemeriksaan online menggunakan HTTPS Cloudflare melalui Wi-Fi atau data seluler. Analisis lokal tetap tersedia saat offline.

Jika versi debug ScamGuard sudah terpasang, Android akan menolak APK release karena tanda tangannya berbeda. Simpan informasi yang diperlukan sebelum menghapus versi debug, karena penghapusan juga menghapus data aplikasi lama. Pengguna baru dapat langsung memasang release. Bagian berikut khusus pengembangan lokal.

## Persiapan

Gunakan Node.js 20.19 atau lebih baru, npm, Android Studio dengan SDK 37, platform-tools, emulator ARM64 Pixel 7 pada Apple Silicon, dan JDK yang kompatibel dengan Gradle Wrapper. Mac yang diuji memakai JBR bawaan Android Studio. Aplikasi dapat dipasang mulai API 26, sedangkan pengujian perangkat memakai Android 17 di Pixel 7. [Versi lingkungan teruji](phase-1.md)

Di Finder buka `~/Downloads/ScamGuard`. Buka subfolder `android/` melalui **Open** di Android Studio dan tunggu Gradle Sync. Buka `backend/` di VS Code untuk mengedit server, atau buka root untuk melihat semua komponen.

## Backend

```sh
cd ~/Downloads/ScamGuard/backend
npm ci
npm run build
npm start
```

Jalankan `curl -fsS http://127.0.0.1:3000/api/v1/health` di Terminal kedua. Server debug perlu tetap di port 3000 karena APK menunjuk ke alamat host emulator `10.0.2.2:3000`. Untuk startup berikutnya sesudah instalasi dependensi, helper `sh scripts/run-local.sh` memeriksa Node dan membangun server sebelum menjalankan proses. Akhiri server dengan **Control+C** pada Terminal yang menjalankannya.

### Safe Browsing

Analisis lokal dan RDAP dapat berjalan tanpa key Google. Untuk proyek pendidikan, aktifkan Safe Browsing API pada project Google Cloud yang sudah disetujui, buat key dengan API restriction ke **Safe Browsing API**, lalu buat file lokal bila belum ada.

```sh
cd ~/Downloads/ScamGuard/backend
[ -e .env ] || (umask 077 && cp .env.example .env)
chmod 600 .env
git check-ignore .env
```

Isi `GOOGLE_SAFE_BROWSING_API_KEY` melalui editor pada file tersebut dan restart server. Jangan menyalin nilainya ke Terminal, screenshot, atau Git. Pada health, `CONFIGURED` menunjukkan key tersedia. Verifikasi keberhasilan melalui pemeriksaan `https://example.org/`. Gunakan project yang tersedia tanpa mengubah billing. [Rujukan penggunaan Safe Browsing](https://developers.google.com/safe-browsing/reference/Appropriate.Usage)

## Emulator dan APK

1. Di Android Studio buka **Device Manager**, jalankan Pixel 7, pilih modul `app` dan varian `debug`, lalu klik **Run**.
2. Untuk APK yang sudah dibangun, seret APK ke jendela Pixel 7 atau jalankan `"$HOME/Library/Android/sdk/platform-tools/adb" -s emulator-5554 install -r /path/to/ScamGuard-debug.apk`. Ganti serial jika hasil `adb devices` berbeda.
3. Buka ScamGuard dari launcher. Selesaikan atau lewati onboarding. Dari **Settings → Backend connection**, tekan **Check connection** dan izinkan akses jaringan sekitar jika Android memintanya.
4. Untuk membuka ulang, gunakan launcher emulator. Untuk restart layanan, hentikan proses lama dengan Control+C dan jalankan `npm start`.

Build lokal melalui `cd android` dan `./gradlew :app:assembleDebug`. Bila Terminal memakai JDK yang salah, atur `JAVA_HOME` ke JBR Android Studio seperti di [handover](PROJECT_HANDOVER.md). APK keluar di `android/app/build/outputs/apk/debug/app-debug.apk`.

| Masalah | Langkah |
| --- | --- |
| Gradle Sync gagal | Periksa Android SDK 37, koneksi repository build, dan pilihan JDK pada Android Studio. |
| Emulator tidak terdeteksi | Tunggu sampai launcher muncul dan cek `adb devices`. Gunakan ADB dari SDK yang sama. |
| Backend tidak tersambung | Cek health dari Mac, port 3000, dan izin jaringan lokal debug. |
| Google Not configured atau authorization error | Cek variabel key, pembatasan API dan restart backend. Jangan menampilkan key. |
| Online tidak tersedia | Lanjutkan dengan hasil lokal. Gunakan bukti QA tersimpan selama demo jika koneksi bermasalah. |
| Kamera tidak tersedia atau izin ditolak | Gunakan **Choose image** dengan fixture QR demo. |
