# Phase 3 — Local Application Features

## Analisis dan batas cakupan

URL, pesan dan password diproses di perangkat. Pemindaian URL menerima HTTP atau HTTPS, memeriksa penulisan host dan struktur, serta tidak membuka alamat, menyelesaikan DNS, mengikuti redirect, atau melakukan lookup reputasi. Daftar host shortener, kata kunci, dan merek merupakan daftar awal. Punycode adalah alasan untuk meninjau host, karena domain internasional juga dapat sah.

Analisis pesan menggunakan pola Indonesia dan Inggris. Tautan HTTP, HTTPS, dan www dapat diteruskan ke URL Scanner melalui tindakan pengguna. Input tetap sementara di memori. Pemeriksaan password menggunakan aturan panjang, kata sandi umum, karakter berulang, pola urutan dan variasi. Generator SecureRandom membuat 24 karakter dengan kombinasi empat kelompok karakter. Pemeriksaan kebocoran belum tersedia.

## Skor

| Jenis | Indikator dan bobot |
| --- | --- |
| URL | HTTP 15, struktur 20, IP 25, shortener 20, IDN 20, subdomain 15, merek pada host tak terduga 35, kata kunci 15 |
| Pesan | Urgensi 15, hadiah 20, blokir 20, OTP 40, password 40, transfer 30, tekanan 20, institusi 15, informasi pribadi 25, tautan dengan indikator risiko URL 25 |
| Password | Pendek 35, umum 65, pengulangan 30, urutan 25, variasi terbatas 10 |

Setiap indikator dihitung satu kali. Jumlah dibatasi 100. Kategori rendah 0–24, sedang 25–54, tinggi 55–100. Pesan tanpa indikator diberi status Inconclusive. Kekuatan password memakai 100 dikurangi bobot kelemahan. Skor adalah indeks heuristik dan tidak dapat menjamin keamanan.

## Data dan navigasi

Room v1 menyimpan waktu, jenis, skor, kategori, enum indikator dan bintang. Bintang adalah metadata yang dapat diperbarui. History mendukung pencarian metadata, filter jenis dan risiko, urutan tanggal, detail, penghapusan satu hasil, dan hapus semua dengan konfirmasi. Dashboard mengamati Flow yang sama. Jumlah pada dashboard adalah jumlah hasil tersimpan. Password tidak dimasukkan dalam statistik karena pemeriksaannya tidak disimpan. Menghentikan penyimpanan melalui DataStore berlaku untuk pemeriksaan berikutnya.

Schema v1 diekspor ke app/schemas. Saat versi bertambah, tambahkan migrasi eksplisit yang mempertahankan baris dan uji terhadap schema sebelumnya. Builder tidak mengaktifkan destructive fallback. Preferensi onboarding dan tiga mode tema memakai DataStore Phase 2.

Materi edukasi tersedia offline dalam sembilan panduan. Tautan rujukan dan share Intent hanya dijalankan atas tindakan pengguna. Rujukan mencakup FTC dan CISA.

## Cakupan selanjutnya

Pemindaian QR, Share Intent masuk, reputasi URL, RDAP dan Pwned Passwords tetap dijadwalkan untuk fase lanjut. Analisis password terpisah dari evaluasi kebocoran sehingga hasil lokal tidak bergantung pada layanan eksternal.

## Verifikasi
Build APK debug dan APK instrumentasi berhasil. Lima belas unit test Android, delapan tes instrumentasi Pixel 7, dan empat tes backend lulus. Lint menghasilkan 0 error dan 59 peringatan, terutama resource, versi dependensi dan lokalisasi. Pemeriksaan index dan riwayat tidak menemukan file terlarang atau pola kredensial.

Build pertama Room/KSP ditolak oleh pemeriksaan source set Kotlin pada AGP. Registrasi source set KSP diizinkan melalui properti Gradle tanpa upgrade AGP. Tes Room menggunakan penutupan eksplisit karena RoomDatabase tidak mendukung Closeable.use pada konfigurasi ini. Regresi UI menemukan tes validasi Domain Inspector memakai label tombol yang salah. Setelah memperbaiki ekspektasi, semua tes instrumentasi lulus.

Enam tes UI diulang dalam mode pesawat. ADB mengonfirmasi tidak ada jaringan default aktif. Alur analisis pesan dan URL, password, riwayat, onboarding, edukasi, navigasi, serta preferensi lulus dalam kondisi tersebut. Koneksi emulator dipulihkan setelah tes.
