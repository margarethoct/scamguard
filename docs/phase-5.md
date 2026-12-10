# Phase 5 — Backend & API Integration

Status **selesai dan terverifikasi**. Safe Browsing v5, RDAP, dan Pwned Passwords telah dikonfirmasi melalui layanan langsung. Fixture regresi provider tetap terbatas pada suite tes.

## Menjalankan secara lokal

1. Dari root ScamGuard, jalankan `cd backend`, `npm ci`, lalu `npm run build`.
2. Untuk RDAP dan mode lokal, jalankan `npm start`. Server mendengarkan di `127.0.0.1:3000`.
3. Buka subfolder `android/` melalui Android Studio. Jalankan build debug pada Pixel 7. Debug mengakses backend melalui `10.0.2.2:3000`. Saat diminta, izinkan akses jaringan lokal untuk koneksi emulator.
4. Buka URL Scanner dan pilih **Analyze on device**. Dari hasil, pilih **Check online reputation**, baca konfirmasi, lalu pilih **Check**. Domain Inspector menyediakan **Look up domain**. Password Analyzer menyediakan **Analyze and check known breaches** secara terpisah.
5. Build release dapat menerima origin HTTPS melalui properti Gradle `scamguardApiBaseUrl`. Origin harus berakhiran garis miring. Transport release menolak cleartext dan menggunakan verifikasi TLS serta hostname bawaan. Deployment produksi belum diperlukan pada fase ini.

## Menyiapkan Google Safe Browsing

Untuk proyek pendidikan nonkomersial, buka Google Cloud Console, buat atau pilih project, lalu aktifkan **Safe Browsing API** dari API Library. Di **APIs & Services → Credentials**, buat API key dan batasi API restriction ke Safe Browsing API. Untuk host dengan IP publik keluar yang stabil, pembatasan IP dapat ditambahkan. [Dokumentasi Appropriate Usage](https://developers.google.com/safe-browsing/reference/Appropriate.Usage)

Salin `backend/.env.example` ke `backend/.env`. Isi `GOOGLE_SAFE_BROWSING_API_KEY` di file lokal tersebut dan restart backend. Simpan key di luar APK, Git, dokumentasi dan percakapan. `GET /api/v1/health` dapat mengonfirmasi bahwa key dikonfigurasi. Respons `CONFIGURED` hanya menandakan nilai tersedia. Coba endpoint pemindaian dengan `https://example.org/` dan periksa status nyata dari penyedia. Hindari mengunjungi atau menguji situs phishing nyata.

## Kontrak REST

Root adalah `http://127.0.0.1:3000/api/v1` pada Mac. Payload POST adalah objek JSON dengan satu kolom dan batas body 16 KiB. URL maksimal 2.048 karakter. Domain maksimal 253 karakter.

| Endpoint | Request | HTTP 200 |
| --- | --- | --- |
| GET /health | Tanpa body | service, status dan providers |
| POST /scan/url | `{"url":"https://example.org/"}` | data.reputation, data.rdap, data.checkedAt |
| POST /inspect/domain | `{"domain":"example.org"}` | data.rdap, data.checkedAt |

`checkedAt` berupa timestamp ISO 8601. `reputation` berisi `status` dan daftar `threats`. Status reputasi meliputi `THREAT_FOUND`, `NO_MATCH`, `NOT_CONFIGURED`, `AUTH_ERROR`, `TIMEOUT`, `RATE_LIMITED`, `UNAVAILABLE`, dan `INVALID_RESPONSE`. Status RDAP meliputi `AVAILABLE`, `UNSUPPORTED`, `NOT_FOUND` dan kegagalan penyedia yang relevan. Pada RDAP tersedia, `source` berisi hostname penyedia dan `registration` berisi `domain`, `registration`, `expiration`, `updated`, `ageDays`, `registrar`, `statuses`, dan `nameservers`. Tanggal, umur, dan registrar yang kosong bernilai null. Daftar yang tidak tersedia kosong.

Kesalahan API memakai bentuk `{"error":"CODE"}`. HTTP 400 mencakup input atau JSON tidak valid, 404 rute tidak tersedia, 413 body terlalu besar, 415 media type atau encoding tidak didukung, 429 limit klien dan 500 kegagalan internal. Kegagalan penyedia dipertahankan sebagai status di respons HTTP 200 saat request valid. Limit server 120 request per menit per IP.

## Arsitektur, privasi, dan gabungan skor

Routes Express memvalidasi input dan meneruskan ke klien penyedia. Body dan URL pengguna tidak dicatat. Logger hanya mencatat nama rute yang telah ditentukan, status dan durasi. Request pengguna tidak diteruskan ke URL asal. Outbound menggunakan HTTPS dengan DNS yang divalidasi dan dipatok per koneksi, menolak IP nonpublik, port kustom, credentials dan redirect. Pemilihan tujuan RDAP bersumber dari bootstrap IANA. Backend mengirim registrable domain berdasarkan Public Suffix List. Parser RDAP memilih kolom registrasi yang diperlukan tanpa meneruskan kontak.

Safe Browsing v5 memakai canonicalization host dan path, ekspresi host suffix serta path prefix, SHA-256 dan prefix 4 byte. Pencocokan hash penuh dilakukan di backend. Cache prefix sementara dibatasi 1.024 entri dan dibatasi TTL penyedia atau 24 jam, mana yang lebih singkat. Bootstrap IANA disimpan selama satu jam. Registrasi domain, URL lengkap, dan cache provider tidak disimpan ke disk. Persetujuan Android mengungkap bahwa backend menerima URL dengan query untuk menghasilkan hash, sementara Google hanya menerima prefix dan RDAP hanya domain. Jangan gunakan URL bertoken privat untuk pemeriksaan online.

Skor lokal tetap tersedia. Kecocokan reputasi memberi skor gabungan minimal 95 dan status High. No match mempertahankan skor lokal. Saat reputasi tidak tersedia, skor gabungan kosong dan level menjadi Inconclusive kecuali indikator lokal sudah High. Umur domain tidak menambah skor. Coverage Complete berarti reputasi dan RDAP keduanya memberi hasil yang dapat dipakai. Indeks 0–100 bersifat heuristik. Safe Browsing dapat melewatkan situs berisiko dan dapat salah menandai situs yang sah.

Pwned Passwords memakai HTTPS langsung dari Android, header Add-Padding dan pencocokan suffix lokal. SHA-1 digunakan hanya untuk protokol range. Password dan hash lengkap tidak dikirim, dicatat, atau disimpan. Retry URL/domain dibatasi dua percobaan yang dipicu pengguna. Room bermigrasi dari v1 ke v2 tanpa menghapus data. Riwayat menyimpan kategori, indikator, status provider, coverage dan agregat threat tanpa menyimpan input asli atau password.

## Verifikasi

- Backend TypeScript berhasil dibangun, 16 tes lulus dan audit npm melaporkan 0 kerentanan. Fixture menguji otorisasi, kuota, timeout, parsing, cache, redaksi, pembatasan outbound dan redirect.
- APK debug dan APK instrumentasi berhasil. 25 unit test Android lulus. Android Lint menghasilkan 0 error dan 72 peringatan.
- Putaran awal Pixel 7 lulus 15 tes sebelum key Safe Browsing dipasang. Domain Inspector dan URL Scanner memanggil backend nyata untuk `example.org`. RDAP memberi data registrasi dari registry .org. Skenario tanpa key memverifikasi status awal `NOT_CONFIGURED`. Migrasi Room mempertahankan baris schema v1.
- Pwned Passwords memberi kecocokan pada fixture password publik melalui range API asli dari Pixel 7. Tes provider Safe Browsing memakai fixture dan tidak mengonsumsi kuota Google.

## Dokumentasi penyedia

- [Safe Browsing v5 hashes.search](https://developers.google.com/safe-browsing/reference/rest/v5/hashes/search)
- [Canonicalization dan hashing Safe Browsing](https://developers.google.com/safe-browsing/reference/URLs.and.Hashing)
- [Bootstrap RDAP IANA](https://www.iana.org/assignments/rdap-dns)
- [Pwned Passwords API v3](https://haveibeenpwned.com/API/v3)

## Regresi tanpa koneksi

Dengan backend dihentikan, Pixel 7 tetap menampilkan skor lokal. Tes memverifikasi dua percobaan online, status gagal yang jelas, dan tombol retry kemudian dinonaktifkan. Tes itu lulus 1/1. Pada uji mode pesawat, ADB mengonfirmasi tidak ada jaringan default. Sepuluh tes lulus, mencakup QR, share, analisis lokal, pengaturan dan fallback online. Pengaturan mode pesawat dipulihkan.

Perbaikan yang ditemukan selama pengerjaan mencakup opsi lookup yang tidak kompatibel dengan tipe Node dan ekspresi prefix path yang sebelumnya dapat memasukkan slash tambahan. Suite backend mengunci normalisasi tersebut dengan fixture. Verifikasi live Safe Browsing yang menutup Phase 5 dicatat di bawah.

## Penutupan Phase 5

Sesi OAuth kedua berhasil setelah URL baru dari Google Cloud CLI diteruskan ke Chrome sebagai satu argumen. Project ScamGuard dibuat dan Safe Browsing API diaktifkan tanpa menautkan billing. API key dibatasi hanya ke safebrowsing.googleapis.com. Key tersimpan di backend/.env dengan izin 0600. Git mengabaikan file itu dan riwayat tidak memuatnya.

Uji langsung pertama menemukan bahwa hashes.search mengembalikan application/x-protobuf, meskipun permintaan memakai Accept JSON. Backend kini mendekode respons biner menggunakan nomor field skema resmi. Tes tambahan mencakup hasil positif, hasil kosong, dan pesan protobuf terpotong. Cache tetap mengikuti durasi penyedia dengan batas lokal.

Panggilan backend ke Google untuk example.org menghasilkan NO_MATCH dengan RDAP AVAILABLE. Fixture phishing resmi Google menghasilkan THREAT_FOUND dengan jenis SOCIAL_ENGINEERING. Pengujian hanya melakukan pencocokan hash dan lookup RDAP. Halaman fixture tidak dibuka.

Tes terarah di Pixel 7 memverifikasi RDAP pada Domain Inspector, respons Safe Browsing nyata, skor gabungan 0/100 Low pada example.org, dan penyimpanan status NO_MATCH dengan coverage COMPLETE di Room. Build APK instrumentasi lulus. Phase 6 belum dimulai.
