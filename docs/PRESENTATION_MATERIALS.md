# Materi presentasi ujian ScamGuard

## A. Studi kasus IT Security

Pesan phishing dapat menyamar sebagai bank, toko, atau layanan populer dan mendesak pengguna mengeklik tautan atau menyerahkan data. ScamGuard ditujukan untuk pengguna Android yang ingin meninjau informasi itu sebelum bertindak, termasuk mahasiswa dan pengguna awam. Tujuannya memberi indikator yang dapat dijelaskan dan tetap tersedia saat offline. [Panduan phishing FTC](https://consumer.ftc.gov/articles/how-recognize-avoid-phishing-scams)

Alur hybrid memulai pemeriksaan di perangkat. Sesudah persetujuan, reputasi Google Safe Browsing dan data registrasi RDAP dipakai sebagai konteks tambahan. Kegagalan provider menghasilkan coverage terbatas. Indeks adalah heuristik dan dapat melewatkan ancaman atau menandai situs yang sah.

## B. Ringkasan aplikasi

ScamGuard mencakup Dashboard, URL Scanner, Message Analyzer, QR Scanner kamera dan galeri, Password Analyzer, Domain Inspector, riwayat, edukasi, tema, dan Android Share. Kotlin dan XML merender antarmuka dari state ViewModel. Room menyimpan ringkasan, DataStore menyimpan preferensi, CameraX dan ML Kit mendukung QR, lalu Retrofit dan OkHttp menangani koneksi.

Backend TypeScript/Express menyediakan REST health, URL scan, dan domain inspection. Google hanya menerima prefix SHA-256, RDAP menerima domain registrable, dan Pwned Passwords menerima prefix SHA-1 langsung dari Android. [Diagram arsitektur](diagrams/system-architecture.svg) · [Alur](diagrams/application-flow.svg) · [Room dan DataStore](diagrams/database.svg)

## C. Pemetaan ke persyaratan ujian

| Kriteria | Pengertian dan implementasi | Bukti dan demonstrasi |
| --- | --- | --- |
| Activities | Layar utama Android. `MainActivity`, `DetailActivity`, `ConnectionActivity`, `ShareReceiverActivity` memakai AndroidX dan View Binding. | Dari Dashboard buka URL Scanner, kembali, lalu buka Backend connection. |
| Explicit Intents | Tujuan Activity ditentukan di aplikasi. `DetailActivity.open` memakai `Intent(context, DetailActivity::class.java)` dan argumen halaman. | Buka tool lalu detail riwayat. Tunjukkan class dan ID hasil yang diteruskan. |
| Implicit Intents | Sistem memilih penerima dari action dan MIME type. `ShareReceiverActivity` menerima ACTION_SEND text/plain. `LocalResultPage` memakai Android Sharesheet. | Bagikan teks aman ke ScamGuard, kemudian buka preview ringkasan keluar. [Bukti](screenshots/phase-7/android-share-intent.png) |
| Testing | JUnit, Espresso dan Node test runner memeriksa aturan, persistence dan HTTP. | Tunjukkan `LocalAnalysisTest`, `OnlinePhaseTest`, dan ringkasan unit, perangkat serta backend. |
| Debugging | Memeriksa jalur eksekusi melalui Logcat, dumpsys dan JDWP. | Buat ulang penjelasan breakpoint `LocalAnalysis.url` dari stack aktual atau bukti disconnect kamera. [JDWP](evidence/jdwp-debugging.txt) |
| Using Support Libraries | AndroidX menyediakan CameraX, Room, DataStore, SplashScreen dan lifecycle. | Pindai QR atau tunjukkan riwayat persisten. Buka `android/app/build.gradle.kts` untuk daftar library. |
| User Interaction | `ToolPage`, `QrPage`, `HubPage` dan Material Components menyediakan validasi, izin, dialog dan filter. | Coba URL kosong, gunakan fixture, ubah filter lalu batalkan dialog hapus. |
| Delightful User Experience | Navigasi, loading/offline state dan preferensi tema memberi konteks selama penggunaan. `MainActivity`, layout XML dan DataStore mendukung perilaku ini. | Ubah Light/Dark, kembali ke Dashboard, dan tampilkan fallback offline. |
| Testing User Interface | Espresso memeriksa navigasi, filter, consent, share dan flow provider. `WorkspaceTest`, `AdvancedFeaturesTest` dan `QualityFlowsTest` memberi cakupan interaksi utama. | Buka hasil UI suite atau putar satu tes terarah yang sudah disiapkan. |
| IT Security case study | `LocalAnalysis`, `HybridRisk` dan provider backend menilai indikator tautan, pesan, dan reputasi. | Pakai example.org dan pesan sintetis. Terangkan coverage, data yang dikirim, dan arti hasil Inconclusive. |

## D. Hasil development dan QA

Baseline terdiri dari 28 kasus unit Android, 18 kasus perangkat dan 17 kasus backend. Pada putaran perangkat online, 17 lulus dan satu tes offline dilewati lalu lulus terpisah. Audit npm dan OSV tidak melaporkan advisori pada cakupan saat QA. Lint akhir 0 error, 63 warning ditinjau. Safe Browsing v5, RDAP dan Pwned Passwords diuji langsung dengan input aman. Bug yang diperbaiki mencakup decoding protobuf Safe Browsing, pencarian riwayat yang memakai nilai berbeda dari hasil gabungan, serta aturan pengecualian backup untuk Android 8–11. Live QR terbukti melalui kamera virtual. [QA report](QA_REPORT.md)

## E. Kesimpulan

ScamGuard memberi cara praktis untuk meninjau sinyal risiko dengan penjelasan dan persetujuan saat online. Pengujian fisik kamera/torch, TalkBack menyeluruh dan restore backup pada Android lama masih terbuka. Riset lanjutan dapat mengukur false positives dan false negatives dengan dataset berlabel, serta menguji variasi perangkat fisik. [Panduan demo maksimal 15 menit](DEMO_GUIDE.md)

## Distribusi Phase 8

Untuk demo dengan APK release, gunakan HTTPS Cloudflare Workers dan fixture `https://example.com/`. APK release sudah diverifikasi dengan server lokal dimatikan. APK debug dari Phase 7 tetap berguna untuk demo pengembangan lokal. Pilih versi sebelum demo karena sertifikat debug dan release berbeda. [Cara instalasi](INSTALLATION.md) · [Bukti QA](QA_REPORT.md)

## Pembaruan 0.2.0

Contoh aman untuk menjelaskan classifier adalah penawaran investasi dengan bahasa informal atau biaya pencairan sintetis yang disiapkan di [evaluasi model](AI_MESSAGE_ANALYZER.md). Tunjukkan perbedaan peringatan keselamatan dan klasifikasi penipuan. Riwayat password hanya menyimpan ringkasan kekuatan serta status breach jika pengguna mengaktifkan History. Jelaskan hasil F1 pada fixture sebagai eksperimen terbatas.
