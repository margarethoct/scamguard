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
