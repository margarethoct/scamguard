# Panduan demo ujian

**Durasi maksimum 15 menit, termasuk penjelasan slide.** Wajah presenter harus tetap terlihat dalam rekaman. Siapkan tampilan kamera presenter dan layar emulator sebelum mulai. Materi ini untuk menyiapkan presentasi dan rekaman.

## Sebelum rekam

1. Buka `android/` di Android Studio dan tunggu sync. Mulai Pixel 7 dari Device Manager. Jalankan varian debug atau pasang APK final.
2. Jalankan `cd ~/Downloads/ScamGuard/backend`, `npm start`, lalu periksa health di Terminal kedua. Bila perlu build terlebih dahulu sesuai [instalasi](INSTALLATION.md). Simpan key di file lokal dan tutup editor file itu saat merekam.
3. Siapkan `https://example.org/`, pesan `Segera kirim kode verifikasi`, domain `example.org`, dan [fixture QR](evidence/qr-camera-fixture.png). Untuk demo breach gunakan fixture publik `password`. Jangan gunakan akun pribadi atau membuka situs phishing.
4. Buka tab bukti QA, tangkapan layar hybrid/offline, dan stack JDWP. Pastikan **Settings → Backend connection** menyatakan status koneksi yang benar.

| Waktu | Isi dan hasil yang diharapkan |
| --- | --- |
| 00:00–02:00 | Jelaskan studi kasus, sasaran pengguna dan batas indeks. Tampilkan diagram Android → backend → penyedia, serta jalur password langsung. |
| 02:00–05:30 | Buka Dashboard dan URL Scanner. Coba input kosong untuk validasi, lalu analisis URL contoh secara lokal. Tunjukkan **Check online reputation**, dialog persetujuan, Safe Browsing, RDAP, coverage dan hasil gabungan. Tunjukkan bahwa hasil penerapan provider dapat berubah. |
| 05:30–08:00 | Bagikan teks aman ke ScamGuard untuk menunjukkan implicit Intent dan review. Jelaskan explicit Intent ke `DetailActivity`. Tunjukkan QR dengan gambar contoh atau gunakan bukti kamera virtual. Tunjukkan CameraX, ML Kit, AppCompat, Room dan DataStore pada kode atau diagram. |
| 08:00–10:30 | Tunjukkan riwayat dan detail, filter, konfirmasi hapus dan pengaturan penyimpanan. Pindah Light/Dark. Nonaktifkan jaringan emulator sebentar untuk menunjukkan hasil lokal dan fallback, lalu pulihkan. |
| 10:30–13:30 | Tunjukkan hasil JUnit, Espresso dan backend. Jika perlu satu demo tes, jalankan `./gradlew :app:testDebugUnitTest --tests '*LocalAnalysisTest'` dari `android/` atau buka laporan yang sudah tersimpan. Tampilkan bukti Espresso dari QA dan stack JDWP di `LocalAnalysis.url`, lalu ringkas perbaikan nyata. |
| 13:30–15:00 | Kesimpulan, batas pemeriksaan, privasi dan persiapan pengujian fisik. Sisakan waktu jika provider offline. |

Jika waktu cukup, gunakan **Look up domain** untuk menunjukkan RDAP sendiri atau buka Password Analyzer dan jelaskan persetujuan breach. Jika backend atau jaringan gagal, tunjukkan bahwa hasil lokal tetap tersedia, kemudian tampilkan [rekaman hasil hybrid yang sudah diverifikasi](evidence/hybrid-result.png) dan beri konteks bahwa itu bukti dari pengujian sebelumnya. Hindari mencoba mengulang permintaan berkali-kali saat merekam.

## Opsi demo release

APK release dapat dipasang pada perangkat atau emulator terpisah dan langsung memakai Worker melalui HTTPS. Untuk alur hazard rendah gunakan `https://example.com/`. Backend lokal hanya diperlukan untuk langkah yang memakai APK debug. Bila registry atau reputasi tidak tersedia, tampilkan analisis lokal dan status provider dari aplikasi.

Untuk tampilan terbaru, masukkan `Depo skrg dijamin cuan` dan jelaskan kategori investasi. Ulangi dengan pesan normal atau latihan keamanan untuk menunjukkan Inconclusive. Gunakan screenshot yang tersedia untuk peringatan ancaman atau detail password. [Evaluasi](AI_MESSAGE_ANALYZER.md)
