# Pemetaan Kriteria Ujian ScamGuard

Proyek memakai Android native Kotlin/XML dengan backend Express. Pada demo, gunakan Pixel 7, backend lokal, dan data uji publik. Untuk pemeriksaan URL pakai example.org. Untuk demo QR pakai gambar yang mengodekan URL contoh tersebut. Untuk pemeriksaan password pakai fixture publik dari pengujian, bukan password akun.

| Kriteria | Implementasi dan lokasi | Bukti dan cara demo |
| --- | --- | --- |
| Activities | MainActivity, DetailActivity, ConnectionActivity, dan ShareReceiverActivity di `android/app/src/main/java/com/scamguard/app/ui/`. Fragment menangani konten layar, Activity menangani shell, lifecycle dan navigasi. | Buka Dashboard, URL Scanner dan Settings → Backend connection. Kembali dari setiap Activity. Lihat screenshot serta hasil Espresso di [evidence](evidence/). |
| Explicit Intents | DetailActivity membuka alat dan riwayat dengan Intent yang menyebut class tujuan dan argumen halaman atau ID hasil. | Buka URL Scanner serta detail riwayat. Perlihatkan `DetailActivity.open` dan `DetailActivity.saved`. |
| Implicit Intents | ShareReceiverActivity menerima ACTION_SEND text/plain. LocalResultPage membuka Android Sharesheet untuk ringkasan. | Bagikan URL contoh ke ScamGuard, tinjau input dan buka preview ringkasan keluar. [Bukti](screenshots/phase-7/android-share-intent.png) |
| Testing | JUnit untuk LocalAnalysis, IncomingText, HistoryFilter dan respons jaringan. Node test runner untuk validasi HTTP, cache dan provider. Room diuji dengan fixture serta migrasi v1→v2. | Buka ringkasan JUnit, Espresso dan backend di evidence. Tunjukkan kasus normal dan kegagalan penyedia. |
| Debugging | Android Logcat dan dumpsys untuk lifecycle serta performa. Log Gradle dan Android Lint untuk build. Backend memakai structured logs tanpa input mentah. | Tampilkan hasil Lint dan bukti kamera dilepas. Ceritakan perbaikan pencarian skor gabungan dan label riwayat domain dari laporan QA. |
| Using Support Libraries | AndroidX AppCompat, CameraX, Room, DataStore, SplashScreen dan Espresso. Material Components menyediakan tema, dialog, navigasi, dan dukungan interaksi. Konfigurasi di `android/app/build.gradle.kts`. | Tunjukkan splash dan bottom navigation, Photo Picker/QR, lalu riwayat persisten. |
| User Interaction | HubPage, ToolPage, IntroductionPage dan QrPage menangani input, pilihan kamera/gambar, persetujuan provider, serta penghapusan dengan konfirmasi. | Isi URL kosong untuk validasi, pindai URL contoh, ubah filter riwayat dan demonstrasikan dialog hapus dengan fixture. |
| Delightful User Experience | Tema terang, gelap dan sistem, pemulihan tab, status offline, progres QR, dan hasil dengan label risiko tekstual. Resource di `android/app/src/main/res/`. | Ubah tema, rotasi jika diperlukan dan buka kembali riwayat. Tunjukkan bahwa hasil lokal tetap terlihat saat jaringan tidak tersedia. |
| Testing User Interface | WorkspaceTest, AdvancedFeaturesTest, LocalFlowTest, OnlinePhaseTest, QualityFlowsTest, dan ConnectionTest di source set androidTest. | Tunjukkan laporan Espresso untuk validasi, alur share, preferensi, pencarian, dan verifikasi hybrid nyata serta offline. |
| IT Security case study | LocalAnalysis dan HybridRisk memakai indikator yang dapat dijelaskan. Backend memeriksa reputasi dengan prefix hash dan RDAP. Android memeriksa kebocoran dengan range API. Riwayat menyimpan ringkasan. | Perlihatkan indeks lokal dan gabungan dari URL contoh, jelaskan keterbatasan no-match, lalu tunjukkan bahwa Share preview tidak memuat URL atau token. |

Rangkaian demo untuk acuan maksimal 15 menit dapat memakai tiga bagian. Gunakan 2 menit untuk tujuan dan arsitektur, 8 menit untuk URL/QR, riwayat, privasi dan Intents, lalu 5 menit untuk tes, debugging, keterbatasan dan penutup. [Laporan QA](QA_REPORT.md)

Finalisasi Phase 6 memperluas perlindungan backup hingga Android 8–11. Untuk studi keamanan, tampilkan manifest APK dan pengecualian database serta DataStore pada [bukti build akhir](evidence/final-build-and-apk.txt). Untuk penilaian pengujian, gunakan [tinjauan lint](evidence/lint-final-review.md) dan status emulator pada [laporan QA](QA_REPORT.md).

Pemeriksaan UI tambahan mencakup status tanpa kamera, penolakan izin, dan fokus TalkBack pada kontrol Back di QR Scanner. Untuk demo QR yang konsisten, siapkan gambar yang mengodekan https://example.org/ dan gunakan Choose image. Cakupan lengkap beserta kasus yang belum terverifikasi tercantum pada [laporan QA](QA_REPORT.md).

Bahan presentasi terperinci dan daftar demonstrasi tersedia di [materi presentasi](PRESENTATION_MATERIALS.md) dan [panduan demo](DEMO_GUIDE.md).

Pembaruan 0.2.0 menambah demonstrasi analisis pesan on-device, migrasi Room 2→3, dan heading semantik light/dark. Pilih fixture dan bukti dari [laporan model](AI_MESSAGE_ANALYZER.md) serta [QA](QA_REPORT.md).
