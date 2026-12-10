# Phase 4 — Advanced Android Features

## Kamera dan pemilih gambar

QR Scanner memakai CameraX 1.5.3 untuk PreviewView, ImageAnalysis dan binding ke view lifecycle. Kamera baru diminta setelah tombol Start camera ditekan. Izin ditolak, kamera tidak tersedia, atau kesalahan sesi tetap menyisakan pilihan gambar. Torch muncul pada perangkat yang melaporkan flash unit. Analisis menahan satu frame dan melepas proxy setelah ML Kit selesai. Sesi berhenti setelah hasil pertama, ketika pengguna menekan Stop, atau ketika meninggalkan layar. Scan again memulai sesi baru.

ML Kit Barcode Scanning bundled 17.3.0 hanya mendeteksi format QR. Photo Picker menggunakan kontrak AndroidX dan akses URI terbatas untuk gambar pilihan. Decode mengecilkan sisi terpanjang menjadi maksimal 2.048 piksel dan menolak dimensi sumber di atas 50.000 piksel per sisi. Aplikasi tidak membuat salinan gambar. Kode berbeda dari satu gambar ditampilkan terpisah, maksimal 12 hasil. Tautan dapat diteruskan ke URL Scanner dan teks lain ke Message Analyzer.

## Activities dan Intents

- MainActivity membuka DetailActivity dengan explicit Intent untuk QR Scanner, fitur analisis, artikel, dan detail riwayat. Detail riwayat mengirim ID baris.
- ShareReceiverActivity diekspor dengan filter ACTION_SEND dan text/plain. Activity memvalidasi action, MIME, panjang dan karakter kontrol. Teks yang valid diperlihatkan untuk review. Tautan utuh diarahkan ke URL Scanner dan pesan dengan tautan menyediakan pilihan review per tautan. Peluncuran biasa dan singleTop menggunakan jalur validasi yang sama.
- LocalResultPage menampilkan dialog pratinjau yang sama dengan teks yang dikirim memakai ACTION_SEND dan Android Sharesheet. Ringkasan mengambil jenis, waktu, indeks risiko atau kekuatan, indikator, dan rekomendasi dari hasil. Data mentah tidak menjadi masukan pembentuk ringkasan.
- Fragment back stack menangani kembali dari alat ke review. Draft hasil QR dan teks berbagi tersimpan sementara dalam ViewModel untuk perubahan konfigurasi. Setelah proses dihentikan, pengguna dapat memilih gambar atau membagikan teks kembali.
- QR atau review saja tidak menghasilkan baris riwayat. Analisis yang dikonfirmasi menggunakan repository Phase 3 dan menghormati preferensi penyimpanan.

## Interaksi dan aksesibilitas

Status QR menggunakan live region dan teks. Preview serta bingkai kamera tidak mengambil fokus pembaca layar. Tombol memiliki label, tinggi minimum 48dp, dan petunjuk izin. Hasil QR ditampilkan sebagai teks tanpa auto-link. Kontrol gulir, inset, warna malam serta tipografi mengikuti shell Material 3. Analisis dan hasil berbagi tetap menggunakan penjelasan tekstual untuk kategori risiko.

## Referensi

- [Rilis CameraX](https://developer.android.com/jetpack/androidx/releases/camera)
- [Panduan ImageAnalysis](https://developer.android.com/media/camera/camerax/analyze)
- [Panduan ML Kit Barcode Scanning](https://developers.google.com/ml-kit/vision/barcode-scanning/android)

## Cakupan setelah Phase 4

Reputasi eksternal URL, RDAP dan pemeriksaan kebocoran password tetap dijadwalkan untuk Phase 5.

## Verifikasi build dan regresi

Build debug dan APK instrumentasi berhasil. Dua puluh unit test, dua belas tes instrumentasi Pixel 7, dan empat tes backend lulus. Lint menghasilkan 0 error dan 68 peringatan. APK debug sekitar 32 MiB setelah menambahkan CameraX dan model bundled. Fixture emulator memakai example.org dan teks sintetis.

Tes perangkat memverifikasi dua kode dalam satu gambar besar, gambar tanpa kode, callback picker dan navigasi URL, pemulihan Activity, penolakan share kosong dan terlalu panjang, serta isi Intent outgoing. Pada putaran pertama ActivityScenario tidak mengenali transisi receiver karena identitas Intent turut dibersihkan. Mempertahankan action dan MIME type sambil membuang payload menyelesaikan kegagalan. Putaran penuh berikutnya lulus 12/12.

## Kamera, offline, dan aksesibilitas pada perangkat

Perintah implicit ACTION_SEND membuka layar review dari cold start dan mengirim input baru ke Activity aktif melalui singleTop. Penolakan izin kamera menampilkan alasan dan pilihan gambar. Setelah pemberian izin pada emulator, preview mencapai status scanning. Camera service mencatat CONNECT ketika preview aktif dan DISCONNECT setelah kembali ke dashboard. Pengaturan izin sementara dipulihkan.

Empat tes QR dan Share Intent juga lulus saat emulator melaporkan tidak ada jaringan default aktif. Mode pesawat dipulihkan. Pada skala teks 150%, judul QR Scanner serta tombol kamera dan pemilih gambar terlihat dan aktif. Walkthrough tema terang dan gelap lulus. Pengujian kamera fisik, pembacaan QR secara langsung melalui lensa, torch fisik, serta sesi TalkBack penuh belum dilakukan. Alur foto diuji dengan callback picker terkontrol dan decoding ML Kit sungguhan pada Pixel 7.

Pemindaian index dan riwayat Git tidak menemukan berkas terlarang atau pola kredensial yang diperiksa.
