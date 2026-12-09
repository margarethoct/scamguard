# ScamGuard

Aplikasi Android native untuk membantu pengguna menilai risiko penipuan digital. Pada Phase 1, aplikasi menyediakan pemeriksaan koneksi ke backend lokal. Status di layar berasal dari respons layanan. Fitur analisis keamanan dimulai pada fase berikutnya.

## Membuka proyek

Buka subfolder `android/` di Android Studio untuk memuat modul aplikasi dan menjalankan Gradle Sync. Di VS Code, buka root `ScamGuard/` untuk mengakses backend, Android, dan dokumentasi dalam satu workspace.

## Menjalankan backend

Dari root proyek, gunakan Node.js 20.19 atau lebih baru dengan dukungan `--env-file-if-exists` (lingkungan teruji tercatat di `docs/phase-1.md`).

```sh
cd backend
npm ci
npm run build
npm start
```

Backend mendengarkan di `127.0.0.1:3000`. Port bawaan dapat diatur melalui `PORT` pada file lokal `.env` sesuai `.env.example`. Build debug Android memakai port 3000. Jalankan `npm run dev` untuk memuat ulang backend saat mengembangkan TypeScript.

## Menjalankan aplikasi

Pilih perangkat virtual Pixel 7 di Android Studio. Jalankan konfigurasi modul `app` dengan varian debug. Pada Android 17 ke atas, izinkan akses perangkat sekitar ketika build debug meminta akses ke jaringan lokal. Tekan **Check connection** untuk memanggil backend melalui alamat host emulator `10.0.2.2:3000`.

Untuk menjalankan pemeriksaan dari terminal baru di root proyek pada Mac ini, gunakan JDK bawaan Android Studio.

```sh
cd android
export JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home"
./gradlew :app:assembleDebug :app:testDebugUnitTest :app:lintDebug
```

APK tersedia pada `android/app/build/outputs/apk/debug/app-debug.apk`. Jalankan `./gradlew :app:connectedDebugAndroidTest` dengan emulator aktif dan backend berjalan pada port 3000 untuk menguji alur koneksi dari UI. Tes backend dapat diulang dari `backend/` dengan `npm test`.

## Arsitektur dan konfigurasi

- `android/app/` memuat Activity berbasis XML dan View Binding. ViewModel menyimpan status koneksi dalam StateFlow. Repository memanggil endpoint melalui Retrofit dan OkHttp dengan batas waktu delapan detik.
- `backend/src/` memisahkan konfigurasi port, proses server, aplikasi Express, dan route health. `backend/tests/` menguji aplikasi melalui HTTP di loopback.
- `docs/phase-1.md` mencatat konfigurasi yang terdeteksi, hasil verifikasi, dan batas cakupan.
- Build debug mengizinkan HTTP khusus host emulator. Build release memakai konfigurasi HTTPS dan menampilkan status belum dikonfigurasi sampai properti Gradle `scamguardApiBaseUrl` diisi dengan origin HTTPS berakhiran `/`.
- Phase 1 dapat dijalankan tanpa kredensial maupun penyedia API eksternal.

## API health

```sh
curl -i http://127.0.0.1:3000/api/v1/health
```

`GET /api/v1/health` memeriksa ketersediaan proses API. Respons HTTP 200 berisi `{"service":"scamguard","status":"ok"}`. Respons ini tidak menilai reputasi URL atau ketersediaan penyedia eksternal. Batas lokal adalah 120 permintaan per menit per IP pada `/api/v1`. Permintaan berlebih menerima HTTP 429 dengan `RATE_LIMITED`. Rute yang tidak dikenal mengembalikan HTTP 404 dengan `NOT_FOUND`. Kesalahan internal menggunakan HTTP 500 dengan `INTERNAL_ERROR`. Semua respons menggunakan `Cache-Control: no-store`.
