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

## Phase 5 — dalam pengerjaan
Kelanjutan dimulai dari c13389c. Phase 5 sebelumnya baru mencapai pembacaan brief dan dokumentasi penyedia. Safe Browsing v5 hashes.search akan mencocokkan hash penuh secara lokal di backend. RDAP memakai bootstrap IANA serta koneksi HTTPS dengan DNS yang dipatok. Pwned Passwords memakai range API di Android. Tidak ada key Safe Browsing lokal yang terdeteksi.

Backend menambahkan POST /api/v1/scan/url dan /inspect/domain, validasi JSON, cache prefix sementara, serta parsing RDAP dari sumber bootstrap IANA. Registrable domain memakai Public Suffix List. DNS outbound divalidasi lalu alamat IP dipatok ke koneksi HTTPS. Redirect ditolak dan request tidak ditujukan ke URL input.

Android menambahkan Retrofit untuk URL dan domain, persetujuan online dari layar hasil, dan pemeriksaan Pwned Passwords opt-in langsung melalui HTTPS. Migrasi Room 1→2 menyimpan status dan agregat ancaman tanpa data mentah. Integrasi Android sedang dikompilasi dan diuji.

Live RDAP berhasil untuk example.org dari backend lokal. Respons hybrid melaporkan RDAP AVAILABLE dan Safe Browsing NOT_CONFIGURED. Lima belas tes backend dan 25 unit Android lulus. Audit npm melaporkan 0 kerentanan. Putaran emulator sedang memverifikasi kedua endpoint dari Android, range Pwned Passwords langsung, serta migrasi Room.

Putaran online Pixel 7 lulus 15/15, termasuk panggilan URL dan Domain Inspector ke backend hidup, hasil RDAP example.org, migrasi Room, dan range Pwned Passwords langsung dari emulator. Verifikasi Safe Browsing dengan key valid masih tertunda. Putaran tanpa backend dan mode pesawat sedang berlangsung.

## Status akhir pengerjaan Phase 5 — parsial
Backend TypeScript dan APK debug/instrumentasi berhasil dibangun. Tes backend 15/15 dan audit npm 0 kerentanan. Unit Android 25/25, Pixel 7 online 15/15, fallback tanpa backend 1/1, dan mode pesawat 10/10. Android Lint 0 error dan 72 peringatan. Integrasi RDAP dan Pwned Passwords terverifikasi secara live. Safe Browsing lulus fixture, tetapi verifikasi live menunggu key valid di backend/.env. Lihat phase-5.md untuk kontrak API, metodologi skor, petunjuk konfigurasi, pengujian dan keterbatasan. Phase 6 belum dimulai.

Commit Phase 5 yang terverifikasi adalah b0f3581 untuk backend dan 8ab0442 untuk Android. Audit index dan riwayat tidak menemukan file terlarang atau pola kredensial setelah fixture userinfo memakai username contoh tanpa password.

## Phase 5 selesai setelah verifikasi live
Google Cloud CLI terautentikasi lewat sesi OAuth baru. Safe Browsing API diaktifkan pada project khusus ScamGuard dan key dibatasi ke API itu. Nilai key hanya berada di backend/.env lokal dengan izin 0600. Tidak ada billing yang ditautkan.

Respons live ternyata memakai protobuf. Decoder berbasis skema resmi ditambahkan dan 16 tes backend lulus. Backend mengonfirmasi NO_MATCH untuk example.org dan SOCIAL_ENGINEERING pada fixture resmi Google. Pixel 7 mengonfirmasi lookup hybrid serta penyimpanan coverage COMPLETE. Phase 6 belum dimulai.

## Phase 6 — QA sedang berjalan
Baseline Phase 5 berada di 1b8d4de. Integrasi langsung Safe Browsing, RDAP, dan Pwned Passwords sudah tercatat. QA akan memeriksa ulang build, regresi, alur pengguna, privasi, konfigurasi release, aksesibilitas, dan artefak akademik. Konfigurasi JVM lokal yang belum dilacak tetap dikeluarkan dari perubahan.

Audit awal menemukan pencarian History memakai skor lokal saat layar menampilkan skor gabungan. Pencarian diselaraskan dengan skor yang tampil. Riwayat Domain Inspector kini menampilkan status RDAP, karena lookup registrasi tidak menghasilkan indeks risiko. Aturan Android 12+ secara eksplisit mengecualikan database dan DataStore dari ekstraksi backup serta transfer.

Regresi final build menghasilkan APK debug dan release unsigned. Suite Android mencatat 28 unit lulus dan 17 perangkat lulus dengan satu tes khusus offline dilewati pada putaran online. Tes tersebut lulus ketika backend dihentikan. Mode pesawat lulus 10/10 dan pengambilan bukti lulus 8/8. Backend 17/17 termasuk SIGTERM. Audit npm 0 kerentanan dan OSV tidak melaporkan advisori untuk 135 modul Maven runtime release.

## Phase 6 — baseline QA pada d085e76
Hasil tercatat di QA_REPORT.md, ACADEMIC_REQUIREMENTS.md dan docs/evidence/. Total 81 eksekusi tes lulus, 0 gagal, 1 dilewati pada putaran online dan diluluskan pada putaran offline. APK debug dapat dipasang pada Pixel 7, release unsigned dihasilkan untuk verifikasi. Cold start emulator 754–808 ms dan empat request hybrid loopback 267–501 ms. Audit arsip APK tidak menemukan key aktif. JDWP mencapai breakpoint LocalAnalysis.url. Preview dan pelepasan kamera terverifikasi. Decoding kamera langsung, torch fisik, perangkat tanpa kamera dan sesi penuh TalkBack masih tertunda. Build debug tersedia di android/app/build/outputs/apk/debug/app-debug.apk. Phase 7 belum dimulai.

Perbaikan Android dan tes terkait dicatat pada `02cf984`. Tes penghentian backend dicatat pada `b8f8ac9`.

Finalisasi meninjau 72 temuan lint. Aturan backup API 26–30 dan resource teks untuk Dashboard, History serta hasil online telah diperbarui. Build dan verifikasi perangkat sedang berjalan.

Build debug, release unsigned, dan APK instrumentasi berhasil. Unit Android 28/28. Lint akhir mencatat 0 error dan 63 warning setelah perbaikan. Tinjauan kategori ada di docs/evidence/lint-final-review.md. Pengujian perangkat lanjutan masih berjalan.

Pixel 7 QA dengan kedua kamera dinonaktifkan lulus: pilihan galeri tersedia dan CameraService tidak memiliki klien ScamGuard. Dialog penolakan izin kamera juga lulus. Fixture streaming pertama terpotong di preview; percobaan dengan fixture lebih kecil sedang berjalan.

TalkBack terikat dan touch exploration aktif di Pixel 7. Fokus visual tombol Back sudah tertangkap. Verifikasi perpindahan fokus dan pengumuman audio masih terpisah.

Regresi hybrid memperlihatkan masalah pemilihan root dialog di Espresso. Tes kini membatasi matcher tombol Check pada dialog persetujuan dan akan dijalankan ulang.

Input QR sintetis dari kamera virtual berhasil didekode setelah fixture diperkecil dan emulator QA dijalankan terisolasi. Bukti memperlihatkan URL example.org dan aksi review. Pemeriksaan CameraService sedang diulang untuk memisahkan klien aktif dari riwayat CONNECT/DISCONNECT.

Build APK instrumentasi berhasil setelah perbaikan matcher. Regresi hybrid live lulus 1/1 dengan Safe Browsing dan RDAP. Tes History, light dan dark sebelumnya lulus 3/3.

CameraService mencatat DISCONNECT setelah decode dan daftar klien aktif kosong. Preview virtual tanpa flash tidak menampilkan aksi flashlight.

## Phase 6 — completed with documented limitations

Build debug, release unsigned, dan APK instrumentasi berhasil. Unit 28/28, tiga tes UI terarah lulus, dan regresi hybrid live lulus setelah perbaikan matcher dialog. Lint 0 error dan 63 warning dari 72 pada baseline. Audit ZIP dan Git tidak menemukan key aktif atau credential yang cocok. Frontend mencakup aturan backup untuk Android 8–11 dan resource label yang ditandai lint. Commit implementasi `0f76a2c` dan perbaikan tes `12cbc90`.

Pixel 7 menyelesaikan decode dari kamera virtual, review URL, pengecekan klien kamera setelah decode, penolakan izin, dan fallback kamera atau torch yang tidak tersedia pada konfigurasi virtual yang diuji. TalkBack terverifikasi sampai fokus Back. Urutan fokus penuh dan audio, pengujian kamera serta torch fisik, dan verifikasi cadangan pada Android 8–11 masih terbuka. Laporan dan bukti ada di QA_REPORT.md, ACADEMIC_REQUIREMENTS.md, dan docs/evidence/. Phase 7 siap menjadi tahap berikutnya dan belum dimulai.

## Phase 7 — dokumentasi dan serah terima

Baseline `a8d3f02` diperiksa bersama source, skema Room dan bukti QA. APK debug Phase 6 dipakai kembali karena finalisasi berfokus pada dokumentasi. README, arsitektur, dan data model mulai diperbarui. Pengambilan bukti layar tambahan sedang berjalan.

Kontrak REST, flow pengguna dan aturan skor dicocokkan dengan route Express, repository serta source Kotlin. Diagram dan materi demo sedang disiapkan.

Panduan instalasi, kebijakan privasi dan dokumentasi kontrol keamanan telah ditambahkan. Helper backend lolos pemeriksaan sintaks.

Diagram SVG arsitektur, alur aplikasi dan skema Room tersedia untuk dipakai pada slide.

Splash, Share Intent, riwayat, detail riwayat, hasil breach dan status offline sudah ditangkap. Picker emulator belum mengidentifikasi fixture aman. Satu hook screenshot ditambahkan ke tes Espresso QR gambar yang sudah ada agar layar hasil dapat direkam secara akurat.

Panduan pengguna, bahan akademik, rencana demo maksimal 15 menit dan dokumen handover telah ditambahkan.

Suite penuh tidak diulang. APK instrumentasi dan tes bukti QR gambar lulus, tes breach untuk screenshot lulus, helper server lulus health lokal. Seluruh layar yang diminta sudah tersedia dengan keterangan sumber bukti.

## Phase 7 — finalisasi dokumentasi selesai

README Inggris, dokumentasi teknis, panduan Indonesia, materi ujian, 19 tangkapan layar, diagram SVG/PNG dan handover tersedia. APK debug yang sudah terverifikasi dipakai kembali dengan hash yang sama. Paket lokal memiliki manifest per file. Kamera dan torch fisik, TalkBack menyeluruh, restore backup Android 8–11, serta TLS produksi tetap menjadi keterbatasan terdokumentasi. PPT dan video menunggu tahap berikutnya.

## Phase 8 — persiapan deployment

Dokumentasi resmi Workers Free telah diperiksa. Wrangler terpasang dan akun belum terautentikasi. Adapter backend mempertahankan route dan provider yang ada, dengan rate limiter edge serta kuota global melalui SQLite Durable Object. Pengujian lokal dan otorisasi Cloudflare masih berlangsung.

Worker lolos dry run Wrangler, backend 17/17, dan runtime lokal memverifikasi health, RDAP, validasi, batas body, HTTP 429 serta kuota global. Deployment publik dan APK release menunggu otorisasi Cloudflare.

Otorisasi Wrangler diterima dan akun tidak memiliki langganan berbayar. Subdomain workers.dev dibuat. Build release kini memakai origin cloud sebagai default dan development tetap memakai loopback emulator.

Worker berhasil di-deploy dan secret Safe Browsing dipasang. Uji HTTPS menemukan decoder reflektif protobuf gagal dengan EvalError di workerd dan registry .org mengembalikan HTTP 429. Decoder kini membaca format wire tanpa evaluasi dinamis. Regresi backend 17/17. Uji cloud menggunakan example.com melalui RDAP .com yang tersedia.

Pixel 7 menjalankan APK release bertanda tangan dengan backend lokal dihentikan. Tiga tes online dan satu tes offline lulus. Pemeriksaan ketentuan Google memicu pembatasan umur cache positif dan klarifikasi peringatan sebelum build final.

## Phase 8 — deployment dan distribusi selesai

Worker Free aktif di `https://scamguard.scamguard-app.workers.dev/`. Tidak ada langganan berbayar yang dilaporkan sebelum deployment dan tidak ada aktivasi billing. Safe Browsing v5, RDAP, HTTPS dan kuota global terverifikasi langsung. Pixel 7 menjalankan release bertanda tangan saat backend lokal berhenti. Tiga tes online, satu tes offline, 28 unit Android dan 17 tes backend lulus. Local backend development dan emulator utama dipulihkan.

Paket `outputs/ScamGuard-Distribution/` berisi APK, checksum, petunjuk pemasangan, panduan penggunaan, dan batasan. Kunci release terenkripsi tersimpan di luar repo dengan passphrase di macOS Keychain. Keterbatasan pengujian dan perbedaan antara limiter edge lokal dan kuota global yang diuji di cloud tercatat dalam laporan QA.

## Pembaruan pasca-Phase 8 — Stage A
UAT fisik dari pengguna menemukan pengecualian password di ScanRepository, level risiko tampil sebagai body text dan aturan pesan belum mencakup solicitasi investasi serta intimidasi langsung. Backend produksi dipertahankan. Studi kelayakan membandingkan model pretrained yang lebih besar dan classifier lokal linear ringkas yang dapat dilatih dengan fixture sintetis tanpa data pribadi.

Stage B — ringkasan password ditambahkan melalui migrasi Room 2→3, status breach memperbarui baris yang sama, dan hasil memakai heading 28 sp tebal serta warna tema. Tes build menunggu Stage C.

Stage C — normalisasi dan aturan bilingual kontekstual serta classifier logistik lokal ditambahkan. Model dan data sintetis dibuat di workspace tanpa data pribadi atau dependensi runtime. Integrasi berjalan di Dispatchers.Default. Evaluasi akhir masih berlangsung.

Stage D — 48 fixture held-out: F1 baseline 0,486, aturan baru 0,818, classifier tunggal 0,667 dan hybrid 0,920. Hybrid mengurangi false negatives dibanding aturan baru (6→1) dengan satu tambahan false positive (2→3). Model dipertahankan dengan gate kontekstual dan fallback. Evaluasi sintetis tidak mengukur performa populasi nyata.

Stage E — build release dan APK instrumentasi berhasil, dengan 33 unit test lulus. APK 0.2.0 memakai sertifikat release 0.1.0. Pixel 7 mengonfirmasi update tanpa uninstall, riwayat URL versi sebelumnya, tema gelap, dan preferensi riwayat. Regresi perangkat dan bukti layar sedang diselesaikan.

Stage E — selesai. Enam tes offline, tiga tes online, dan pengujian profil tambahan lulus pada Pixel 7. Scan History menampilkan ringkasan password generik dari alur aplikasi. Enam tangkapan layar, model card, dan bukti audit tersedia. Distribusi 0.2.0 menyertakan APK bertanda tangan dan checksum. APK 0.1.0 tetap tersedia. Ponsel fisik dan runtime Android 8 belum diuji untuk pembaruan ini.

## Rilis 0.2.1 — investigasi UAT perangkat fisik

Pengguna melaporkan tiga perbaikan 0.2.0 tidak terlihat di perangkat fisik. Audit terhadap kedua APK distribusi menemukan bahwa DEX 0.2.0 memuat classifier, scanner history password dan teks peringatan intimidasi. Resource level risiko memiliki varian tema terang dan gelap. Hash distribusi sesuai dan sertifikat 0.1.0 serta 0.2.0 sama. Verifikasi runtime melalui UI release sedang berjalan.

APK terpasang pada clone upgrade Pixel 7 memiliki SHA-256 yang sama dengan file distribusi 0.2.0. Alur UI 0.2.0 menambahkan Password Analysis, menampilkan heading light/dark, dan menghasilkan semua klasifikasi yang diharapkan. Probe tambahan menghasilkan 25 poin dari indikator classifier. About 0.2.1 membaca versi dan build dari PackageManager. Clean build release dengan cache build nonaktif berhasil dan 33 unit test lulus. Pengujian fresh install dan distribusi final masih berlangsung.

Upgrade distribusi 0.1.0 → 0.2.0 → 0.2.1 pada Pixel 7 mempertahankan riwayat dan preferensi. UI 0.2.1 menampilkan versi/build aktual dan memberikan hasil yang sama pada fixture pesan. Tes tambahan memeriksa heading, kontras tema, dan berkas Room/WAL setelah scan password dummy. Kedua tes lulus. Clone upgrade dihentikan dan pengujian baru berjalan pada clone terpisah.

Investigasi 0.2.1 selesai. Instalasi baru dan upgrade dari APK distribusi lulus pada dua clone Pixel 7, termasuk pengecekan offline. Perilaku yang dilaporkan pada ponsel belum dapat direproduksi di emulator. Paket final bernama `ScamGuard-v0.2.1-release.apk`, versi 0.2.1 build 3, dengan checksum dan release notes. Clone uji, artefak build yang bisa dibuat ulang, dan APK lama 0.1.0 sudah dibersihkan. Rilis 0.2.0 menjadi satu-satunya salinan rollback release. Panduan diagnosis ponsel ada di QA_REPORT.md.
