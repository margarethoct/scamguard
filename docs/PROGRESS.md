# Progress ScamGuard

- Phase 1 selesai dan terverifikasi.
- Phase 2 sedang diverifikasi. Ikon, splash, onboarding, dashboard, alat, riwayat kosong, edukasi, pengaturan dan tema telah diimplementasikan.
- Phase 3–7 belum dimulai.

## Keputusan
Kotlin dan XML, MVVM, Material 3 dipertahankan. Preferences DataStore menyimpan tema dan onboarding. AndroidX SplashScreen mendukung startup. Analisis keamanan tetap berstatus belum tersedia. Statistik palsu tidak ditampilkan.

## Verifikasi terakhir
APK instrumentasi berhasil dibangun. Eksekusi tes perangkat terputus. Verifikasi lengkap, screenshot dan push masih menunggu.

Build debug dan unit test lulus, lint 0 error. Tes perangkat menemukan tab hilang saat perubahan tema. Pemulihan tab kini disimpan eksplisit dan sedang diuji ulang.

## Milestone antarmuka terverifikasi
Enam tes instrumentasi lulus pada Pixel 7, termasuk walkthrough dua tema, onboarding, validasi, privasi password, pengaturan dan regresi koneksi. Empat unit test repository lulus. Tiga puluh screenshot tersimpan di docs/screenshots/phase-2/ dan diperiksa secara visual. Pemulihan tab saat tema berganti telah diperbaiki.

## Status akhir
Phase 1 selesai. Implementasi Phase 2 dan regresi Pixel 7 selesai, menunggu review pengguna. Phase 3, 4, 5, 6 dan 7 belum dimulai.

Verifikasi akhir menghasilkan 14 tes lulus, lint 0 error dan 49 warning. Audit npm nol kerentanan. Laporan lengkap ada di phase-2.md. Screenshot berada di screenshots/phase-2/. Tidak ada blocker build. Pengujian perangkat selain Pixel 7 dan TalkBack tetap menjadi batas pemeriksaan. Langkah berikutnya adalah review visual pengguna.

File gradle-daemon-jvm.properties yang dibuat Android Studio sebelum kelanjutan sesi tetap menjadi konfigurasi lokal belum dilacak.

## Phase 3 — dalam pengerjaan
Phase 2 telah diterima untuk melanjutkan. Pemeriksaan awal menemukan main sinkron dengan origin dan satu file konfigurasi JVM IDE belum dilacak. Room 2.7.2 dan KSP ditambahkan untuk menyimpan hasil lokal. Kotlin/XML, AGP dan DataStore dipertahankan.

Mesin analisis lokal URL, pesan Indonesia/Inggris, dan password telah ditulis. Skor menggunakan bobot indikator, dibatasi 100, dan tidak membuat permintaan eksternal. Pengujian dan integrasi UI menyusul.

Room, detail hasil, Dashboard/History reaktif, filter dan CRUD riwayat, serta sembilan panduan offline telah ditulis. Riwayat tidak memuat bahan input asli. Verifikasi build dan perangkat sedang berlangsung.

Milestone build dan penyimpanan terverifikasi. Build debug serta APK tes berhasil. Unit test 15 lulus dan Lint 0 error dengan 59 warning. Tes Room pada Pixel 7 lulus untuk baca ulang dari file, bintang, hapus, serta penolakan penyimpanan password dan pemindaian saat riwayat dimatikan. Alur pesan ke URL serta riwayat lulus. Regresi keseluruhan dan pengujian tanpa jaringan dicatat saat selesai.

Suite lengkap pada Pixel 7 lulus 8/8 setelah label tombol pada tes Domain Inspector diperbaiki. Regresi backend lulus 4/4. Build dan pemeriksaan keamanan index selesai. Suite tambahan offline masih berjalan.

## Status akhir Phase 3
Phase 3 selesai. Build APK debug dan APK instrumentasi berhasil. Unit test Android 15/15, tes perangkat 8/8, backend 4/4. Enam tes perangkat yang diulang tanpa jaringan juga lulus. Android Lint mencatat 0 error dan 59 peringatan. Perubahan fitur ada pada commit ad23031 di main privat. Dokumentasi mencatat aturan skoring dan strategi migrasi Room. Phase 4 dan 5 menunggu giliran dalam roadmap. Pekerjaan berikutnya adalah kamera dan decoding QR serta Share Intent masuk pada Phase 4.

## Phase 4 — dalam pengerjaan
Main sinkron dengan origin setelah Phase 3. CameraX 1.5.3 dan ML Kit Barcode Scanning bundled 17.3.0 dipilih untuk preview, analisis frame dan decoding offline. Kotlin/XML, Room, DataStore, AGP, dan alur analisis lokal dipertahankan. Konfigurasi JVM IDE yang sudah ada tetap lokal.

QR milestone ditulis. CameraX mengikat preview dan ImageAnalysis ke lifecycle layar dengan backpressure, permintaan izin, kontrol torch dan penghentian kamera setelah hasil. Model bundled membaca gambar pilihan tanpa akses penyimpanan global. Gambar dibatasi saat decode dan ditampilkan sebagai teks nonklik. Verifikasi perangkat menyusul.

Share Intent masuk dan keluar terhubung. Receiver membatasi ACTION_SEND dengan text/plain dan maksimal 8.000 karakter. Pengguna meninjau input sebelum masuk alat. Bagian hasil menyusun ringkasan dari skor, indikator, waktu, dan rekomendasi, lalu meminta konfirmasi sebelum Sharesheet. Input asli tidak masuk ringkasan.

Build debug dan APK tes berhasil, 20 unit test lulus, Lint 0 error dan 68 peringatan pada putaran pertama. Pixel 7 memverifikasi decoding dua QR dalam gambar besar, gambar kosong, picker dan navigasi ke URL Scanner. Tes Share Activity putaran pertama macet di PRE_ON_CREATE setelah Intent asli dibersihkan. Receiver kini hanya mempertahankan action dan MIME type untuk identitas lifecycle. Payload, ClipData dan URI tidak diteruskan. Suite sedang diulang.

Empat tes perangkat baru lulus setelah perbaikan identitas Intent. Cakupan meliputi decoding multi-QR, picker dan pemulihan halaman, validasi share, serta isi Sharesheet tanpa token fixture. Regresi backend 4/4. Pengujian kamera dan mode pesawat masih menunggu hasil.

Regresi lengkap lulus 12/12 pada Pixel 7. Build akhir dan unit test lulus. Laporan Phase 4 mencatat arsitektur, pembatasan data, dan perbaikan ActivityScenario. Verifikasi tambahan kamera dan offline belum selesai saat milestone ini dicatat.

## Status akhir Phase 4
Phase 4 selesai dan sudah diverifikasi. Build berhasil, 20 unit test Android, 12 tes perangkat, dan 4 tes backend lulus. Empat tes Phase 4 juga lulus tanpa jaringan default. Lint 0 error, 68 peringatan. Uji langsung memverifikasi cold/warm share, izin kamera ditolak, preview aktif, dan kamera dilepas saat kembali. Kontrol QR diperiksa pada font 150%. Kamera dan torch fisik serta TalkBack penuh belum diperiksa. Detail di phase-4.md. Implementasi tersedia di commit 6eb8843 pada main privat. Phase 5 siap menjadi tahap berikutnya.
