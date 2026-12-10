# Phase 2 — UI/UX Development

## Hasil
Kotlin/XML menyediakan onboarding, dashboard, lima alat, hasil kosong, riwayat kosong, edukasi, artikel, Settings, About & Privacy. Ikon adaptif dan splash memakai vector. Bottom navigation membuka Home, History, Learn dan Settings. Explicit Intent membuka detail dan koneksi. Implicit Intent membuka sumber artikel dan membagikan tautan publik.

Light, Dark dan Follow System disimpan melalui DataStore. Palet mengikuti brief. Tipografi native sans-serif 12–32sp, gutter 20dp/40dp, lebar maksimum 640dp, scrolling dan minimum tombol 48dp diterapkan. Grid menjadi daftar pada layar sempit atau font besar.

## Interaksi dan status
Form memvalidasi input. Hasil tetap menunjukkan analisis belum tersedia. Dashboard dan history menggunakan empty state. Picker gambar QR berfungsi, decoding menunggu fase selanjutnya. Password dihapus saat meninggalkan layar dan tidak disimpan dalam draft. Layar password berisi input dilindungi FLAG_SECURE. Koneksi backend memiliki loading, success, error dan retry. Shell menampilkan banner offline berdasarkan status jaringan.

## Verifikasi aktual
- Build debug serta APK instrumentasi berhasil.
- 4 unit test Android lulus.
- 6 instrumentasi Pixel 7 lulus, termasuk koneksi, walkthrough kedua tema, validasi, persistensi preferensi serta privasi password.
- 4 tes backend lulus. Audit npm nol kerentanan.
- Android Lint 0 error, 49 warning, termasuk versi dependensi, resource belum digunakan, layout dan rekomendasi API.
- 30 PNG 1080 × 2400 diperiksa melalui lembar kontak light/dark. Tersimpan pada docs/screenshots/phase-2.
- Pemindaian index serta riwayat Git tidak menemukan file terlarang atau pola kredensial yang diperiksa.

## Perbaikan
Tab Settings sempat hilang saat tema berganti. Selected tab kini disimpan dan dipulihkan eksplisit. Pengujian ulang enam tes perangkat lulus. Pemanggilan Fragment ViewModel memakai ViewModelProvider yang tersedia. Impor Espresso yang ambigu sudah diperbaiki.

## Batas dan pekerjaan berikutnya
Analisis lokal, skor, Room history, kamera/decoding QR, RDAP, reputasi eksternal dan breach check belum diimplementasikan. Semua halaman menyatakan status tersebut. Pengujian visual dilakukan pada Pixel 7. Tablet fisik, TalkBack dan seluruh versi API 26–37 belum diuji langsung. Splash mengikuti durasi startup sistem. Screenshot tersedia untuk 15 halaman pada masing-masing tema.

Pengguna meninjau tampilan Phase 2 sebelum Phase 3 dimulai.
