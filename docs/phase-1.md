# Phase 1 · Environment and Foundation

Pemeriksaan dilakukan pada 10 Desember 2026 WIB di `~/Downloads/ScamGuard`. Pembuatan direktori `docs/` mengonfirmasi akses tulis langsung. Saat diperiksa, root hanya memiliki konfigurasi Android Studio di `.idea/`. Git sebelumnya menemukan repositori induk di direktori home. Proyek kini memakai repositori lokal tersendiri pada branch `main`. Konfigurasi IDE yang sudah ada tetap di luar riwayat Git.

## Lingkungan yang diperiksa

| Komponen | Hasil pemeriksaan |
| --- | --- |
| Mac | macOS 27.0.1, ARM64, RAM 8 GiB |
| IDE | Android Studio 2026.2, Visual Studio Code 1.150.0 |
| Java | OpenJDK sistem 26.0.2, JBR Android Studio 25.0.4.1 digunakan untuk build |
| Android | Platform SDK 37.0 dan Build Tools 36.0.0, minimum aplikasi API 26 |
| Emulator | AVD aktif `Pixel_7`, image ARM64 Android 17, API 37.2 |
| ADB | Platform Tools 37.0.3, ADB 1.0.41 |
| Build | Gradle Wrapper 9.3.1, Android Gradle Plugin 9.1.1, Kotlin bawaan AGP |
| Backend | Node.js 20.20.2, npm 10.8.2, TypeScript 5.9.3, Express 5.3.0 |
| Git | 2.56.0, nama dan email author tersedia saat diperiksa |

Gradle dan ADB tidak ditemukan melalui PATH shell awal. Build memakai wrapper proyek dan pengujian perangkat memakai ADB dari `~/Library/Android/sdk/platform-tools`. Gradle Wrapper serta distribusinya diverifikasi menggunakan checksum resmi. Versi AGP dipilih berdasarkan platform dan Build Tools yang sudah tersedia. [Kompatibilitas AGP 9.1.1](https://developer.android.com/build/releases/agp-9-1-0-release-notes)

## Hasil backend

| Pemeriksaan | Hasil |
| --- | --- |
| Kompilasi TypeScript strict | Berhasil |
| Health, header cache, identitas dan status layanan | Lulus |
| Respons JSON untuk rute tidak dikenal | Lulus |
| Batas permintaan dan HTTP 429 | Lulus |
| Validasi port | Lulus |
| `npm start` dan GET dari Mac | HTTP 200, `{"service":"scamguard","status":"ok"}` |
| `npm run dev` di port sementara | HTTP 200 dengan payload yang sama |
| Audit npm saat instalasi | npm melaporkan 0 kerentanan pada saat pemeriksaan |

Pemeriksaan awal `npm run dev` menghasilkan `ERR_MODULE_NOT_FOUND` untuk `watch`. Memindahkan subperintah `watch` tepat setelah `tsx` memperbaiki startup. Permintaan HTTP di port terpisah memverifikasi perbaikan.

## Hasil Android dan temuan debugging

Keempat unit test repository memeriksa respons sehat, identitas layanan yang salah, endpoint tanpa konfigurasi, dan kegagalan I/O. Pada debug, hanya host emulator `10.0.2.2` yang menerima HTTP. Pada API 37 ke atas, penekanan tombol meminta izin jaringan lokal ketika diperlukan. Build release hanya menerima origin HTTPS. [Izin jaringan lokal Android](https://developer.android.com/privacy-and-security/local-network-permission)

Saat putaran uji perangkat pertama, Logcat dan laporan instrumentation menunjukkan `NoSuchMethodException: android.hardware.input.InputManager.getInstance` dari Espresso 3.6.1. Dependensi tes diperbarui ke Espresso 3.7.0 dan AndroidX Test Ext JUnit 1.3.0. [Catatan rilis Espresso](https://developer.android.com/jetpack/androidx/releases/test#espresso-3.7.0)

Gradle sempat melaporkan perbedaan versi metadata SDK XML antara SDK lokal dan perangkat build. Build APK debug pertama tetap berhasil. Laporan Android Lint ada di `android/app/build/reports/lint-results-debug.html`. Rincian unit test ada di `android/app/build/reports/tests/testDebugUnitTest/`. Hasil uji perangkat ada di `android/app/build/outputs/androidTest-results/connected/debug/`.

## Verifikasi akhir

| Pemeriksaan | Hasil |
| --- | --- |
| Build APK debug | Berhasil, `android/app/build/outputs/apk/debug/app-debug.apk` |
| Unit test Android | 4 lulus, 0 gagal, 0 dilewati |
| Espresso pada Pixel 7 | 1 lulus, 0 gagal, 0 dilewati. Tombol memanggil backend dan status bertahan setelah Activity dibuat ulang. |
| Uji APK langsung dari layar emulator | Tombol menampilkan **Connected to the ScamGuard service.** setelah izin lokal tersedia |
| Android Lint debug | 0 error, 13 peringatan. Sebelas mengenai versi Gradle atau pustaka, satu aturan ekstraksi data, dan satu ikon launcher yang dijadwalkan pada Phase 2. |
| Total pengujian otomatis backend dan Android | 9 lulus |

![Hasil pemeriksaan koneksi ke backend lokal pada Pixel 7](pixel-7-connection.png)

## Batas fase

Pemeriksaan koneksi menguji ketersediaan API. Dashboard, navigasi utama, pemindai, penyimpanan riwayat, dan integrasi reputasi termasuk fase berikutnya. Seluruh layanan fase ini dijalankan lokal. File LICENSE mencadangkan hak pemilik proyek selama pilihan lisensi distribusi belum ditetapkan.
