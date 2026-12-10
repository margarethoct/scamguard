# Panduan pengguna ScamGuard

Antarmuka aplikasi menggunakan bahasa Inggris. Mulai dari **Home**. Jika ini pemakaian pertama, baca pengantar atau gunakan **Skip introduction**. Dashboard menampilkan alat dan aktivitas riwayat yang benar-benar tersimpan.

| Fitur | Cara memakai | Cara membaca hasil |
| --- | --- | --- |
| URL Scanner | Tulis `https://example.org/`, lalu **Analyze on device**. Jika ingin, tekan **Check online reputation** dan setujui dialog. | Indeks lokal menjelaskan indikator. Jika tersedia, indeks gabungan mempertimbangkan reputasi. |
| Message Analyzer | Tempel contoh seperti `Segera kirim kode verifikasi`. Tekan **Analyze on device**. | Baca indikator dan tinjau setiap tautan secara terpisah. Jangan memberi OTP atau informasi akun. |
| QR Code Scanner | Pilih **Start camera** atau **Choose image**. Gunakan [gambar demo](evidence/qr-camera-fixture.png). | Baca teks hasil. Gunakan **Review in URL Scanner** atau **Review in Message Analyzer** sesuai isi. |
| Password Analyzer | Gunakan contoh publik seperti `password` atau **Generate password**. Pilih analisis lokal atau **Analyze and check known breaches** dan setujui dialog. | Hasil lokal mengukur kelemahan. Jika ada kecocokan kebocoran, ganti password yang sama pada akun terkait. |
| Domain Inspector | Ketik `example.org`. Dari hasil, pilih **Look up domain**. | RDAP memberi konteks registrasi. Umur domain tidak menetapkan tingkat risiko. |
| Scan History | Buka **History**, cari, filter, urutkan, buka detail, beri bintang atau hapus. | Detail menyimpan ringkasan. Gunakan konfirmasi **Clear all history** untuk mengosongkan riwayat. |
| Security Education | Pilih **Learn** dan buka artikel. | Cocok untuk melihat langkah pencegahan dan memeriksa permintaan meragukan. |
| Settings | Pilih tema **Light**, **Dark**, atau sistem. Atur **Save scan history** dan cek koneksi backend. | Mematikan riwayat menghentikan penyimpanan berikutnya. Hapus riwayat lama dari tab History. |
| Android Share | Pilih berbagi teks dari aplikasi lain, pilih **ScamGuard**, lalu tinjau input. Dari hasil, **Share scan summary** menampilkan ringkasan untuk dibagikan. | URL atau pesan yang diterima tetap perlu ditinjau sebelum analisis. |

**Low, Medium, High** merangkum indikator heuristik. **Inconclusive** berarti bukti yang tersedia belum cukup. **No known threat match** hanya berlaku pada pengecekan provider tersebut. Saat offline, lanjutkan dengan analisis lokal atau pilih gambar QR. Verifikasi permintaan sensitif melalui aplikasi resmi atau kontak tepercaya. [Algoritma](RISK_SCORING.md) · [Privasi](PRIVACY_POLICY.md)
