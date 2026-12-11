# Quality Assurance Report — ScamGuard

## Lingkungan dan metode

- Workspace lokal ScamGuard, versi aplikasi 0.1.0. Baseline API terverifikasi pada commit `1b8d4de`. Build QA awal tercatat di [build-and-lint.txt](evidence/build-and-lint.txt). Hash APK yang berlaku setelah finalisasi ada di [bukti build akhir](evidence/final-build-and-apk.txt).
- MacBook Air Apple Silicon, macOS 27.0.1, Node.js 20.20.2, JDK 25 bundel Android Studio, Gradle 9.3.1 dan AGP 9.1.1.
- Pixel 7 AVD ARM64, Android 17 API 37.2, emulator 37.3.10.0. Pemeriksaan dilakukan pada build debug, melalui UI, ADB, JUnit, AndroidX Test, Espresso, Logcat dan debugger JDWP.
- Fixture memakai domain publik contoh, URL uji resmi Google, QR sintetis, dan password demo. Mock hanya dipakai dalam tes. Hasil provider langsung tercatat terpisah.
- Build Android melalui assembleDebug, assembleRelease, testDebugUnitTest, lintDebug dan connectedDebugAndroidTest. Backend melalui npm test, npm audit, proses server nyata, serta permintaan loopback.

## Hasil pengujian baseline Phase 6

| Putaran | Dipilih | Lulus | Gagal | Dilewati |
| --- | ---: | ---: | ---: | ---: |
| Android JUnit | 28 | 28 | 0 | 0 |
| Backend Node/TAP | 17 | 17 | 0 | 0 |
| AndroidX/Espresso online | 18 | 17 | 0 | 1 |
| Backend dihentikan | 1 | 1 | 0 | 0 |
| Pixel 7 dalam mode pesawat | 10 | 10 | 0 | 0 |
| Pengambilan bukti Espresso | 8 | 8 | 0 | 0 |
| **Total eksekusi yang dipilih** | **82** | **81** | **0** | **1** |

Baseline memiliki 63 kasus otomatis unik: 28 unit Android, 17 backend, dan 18 instrumentasi. Tabel mencatat 82 eksekusi terpilih karena kasus instrumentasi diulang pada beberapa kondisi. Tes fallback dilewati pada putaran online dan lulus pada putaran tersendiri dengan backend dihentikan serta mode pesawat. Tidak ada kasus otomatis yang terblokir pada rangkaian akhir. Skenario manual terbatas dicatat di bagian akhir. Cakupan baris kode belum diukur. Android Lint pada baseline melaporkan **0 error dan 72 warning**, terutama sumber daya, versi dependensi, dan lokalisasi.

- [JUnit, AndroidX, Espresso, dan rerun perangkat](evidence/android-tests.txt)
- [TAP backend dan audit npm](evidence/backend-tests.txt)
- [Status build dan checksum APK](evidence/build-and-lint.txt)

## Alur end-to-end

| Alur | Hasil yang diharapkan | Hasil aktual |
| --- | --- | --- |
| A — URL | Skor lokal, persetujuan online, Google + RDAP, skor gabungan, riwayat dan statistik | `example.org` menghasilkan NO_MATCH, RDAP AVAILABLE, indeks 0/100 Low dan coverage COMPLETE. Baris diperbarui di Room. Pengujian dashboard dengan dua fixture memastikan angka berubah setelah hapus. |
| B — Pesan | Deteksi aturan, indikator, ekstraksi URL, dan riwayat | Pesan Indonesia menghasilkan High dan tautan diteruskan ke URL Scanner. Penyimpanan, baca, bintang, serta penghapusan hasil lulus. Kasus bahasa Inggris tercakup dalam unit test. |
| C — QR | Decoding, review isi dan pengalihan ke alat yang sesuai | Pemilih gambar diuji melalui callback terkontrol dan decoding ML Kit nyata pada Pixel. Tautan hasil diteruskan ke URL Scanner dan gambar kosong tidak menghasilkan data. Preview kamera, penolakan izin, serta pelepasan kamera diverifikasi. |
| D — Password | Analisis lokal, generator, kontrol visibilitas, pemeriksaan kebocoran dan rekomendasi | Espresso memeriksa hasil generator 24 karakter, mask/visibility, match Pwned Passwords dari tombol UI dan pengosongan input saat kembali. |
| E — Domain | Domain valid mengembalikan informasi registrasi, tanpa skor keamanan semu | Domain Inspector memanggil backend yang berjalan. Registrasi dan umur domain tampil. Baris riwayat memakai status RDAP. Domain tidak didukung dan domain tidak ditemukan diuji langsung. |
| F — Share | Input text/plain perlu review dan ringkasan bebas data asli | Espresso memverifikasi penerimaan, validasi, Activity recreation, review, dan outgoing Sharesheet yang bebas token fixture. |
| G — Privasi | Preferensi tersimpan dan hasil tidak ditulis ketika penyimpanan dimatikan | DataStore bertahan setelah Activity dibuat ulang, dan tes repository menolak tulis ketika riwayat dimatikan serta untuk password. Pengujian clear-all hanya berjalan pada database emulator yang awalnya kosong. |

Migrasi Room v1→v2 mempertahankan baris, indikator dan status bintang. Tes file database memeriksa reopen, update, remove, dan clear. Espresso menggunakan filter tipe, pencarian indikator, urutan tanggal dan konfirmasi sebelum penghapusan. Unit test memastikan filter tipe dan risiko dapat digabung serta skor gabungan dapat dicari.

## API langsung dan kegagalan terkontrol

- Safe Browsing v5 mengembalikan NO_MATCH pada example.org. Fixture resmi mengembalikan THREAT_FOUND dengan SOCIAL_ENGINEERING. Pengujian hanya memakai API, tanpa membuka situs fixture.
- RDAP menemukan registry yang tepat, memberi data registrasi dan umur untuk domain contoh, UNSUPPORTED untuk suffix .invalid, dan NOT_FOUND untuk domain uji yang tidak terdaftar.
- Pwned Passwords mengembalikan match nyata untuk fixture password publik, termasuk melalui tombol UI. Unit test memastikan zero-padding tidak diperlakukan sebagai kecocokan serta respons rusak diberi status unavailable.
- Mock backend memeriksa key tidak terpasang, otorisasi gagal, kuota, timeout, respons tidak valid, cache prefix, redaksi, rate limit dan redirect. Tes proses memastikan server melayani health lalu keluar dengan kode 0 setelah SIGTERM.
- Backend mati diuji terpisah. Hasil lokal tetap tersedia dan tombol retry dinonaktifkan setelah dua upaya. Mode pesawat menunjukkan tidak ada jaringan default dan 10 tes lulus. Tidak ada hasil provider buatan.

[Hasil provider langsung](evidence/live-api.txt)

## Bug dan debugging

| Temuan dan reproduksi | Penyebab | Perbaikan dan verifikasi |
| --- | --- | --- |
| Cari skor 95 pada History setelah hasil hybrid yang menampilkan 95 tetapi memiliki skor lokal 15. Baris dapat tidak ditemukan. | Pencarian memakai skor lokal, sementara row menampilkan skor gabungan. | Filter memakai nilai yang sama dengan UI. Unit test menunjukkan pencarian 95 mengembalikan hasil yang tepat. |
| Simpan pemeriksaan Domain Inspector lalu buka History. Baris sempat tampil sebagai indeks 0/100. | Formatter umum mengasumsikan semua jenis menghasilkan skor risiko. | Row domain menampilkan status RDAP dan waktu. Regresi Domain Inspector, riwayat dan unit test lulus. |
| Pemeriksaan Lint menandai kebijakan backup lama. | allowBackup saja tidak mendeskripsikan transfer Android modern. | Aturan Android 12+ mengecualikan database dan DataStore untuk cloud backup dan device transfer. XML terkemas diverifikasi dengan aapt2. |

Debugger JDWP berhenti pada LocalAnalysis.url ketika fixture diterima Share Intent. Stack memuat call chain validasi dan Activity. Local variables tidak dicetak. Camera service mencatat DISCONNECT saat kembali ke dashboard. Gradle managed test membersihkan instalasi setelah suite tersambung, sehingga screenshot dikumpulkan dengan pemasangan ulang APK yang sama dan rerun terarah.

- [Stack debugger](evidence/jdwp-debugging.txt)
- [Camera service](evidence/camera-lifecycle.txt)
- [Log build dan Lint](evidence/build-and-lint.txt)

## Performa dan lifecycle

Tiga cold launch setelah onboarding di Pixel 7 menghasilkan TotalTime 808, 804 dan 754 ms. Snapshot dashboard PSS 70.524 KiB dan preview kamera PSS 88.423 KiB. Satu sampel CPU idle tercatat 0,0%. gfxinfo merekam 26 frame pada sampel startup, dengan empat frame ditandai janky. Empat request hybrid loopback menghasilkan 501, 286, 291 dan 267 ms dengan backend dan provider tersedia. Ini adalah sampel pengembangan emulator dan bukan benchmark perangkat fisik.

CameraX melepaskan kamera saat keluar. Room memakai query suspend/Flow dan Retrofit memakai coroutine. Analisis input lokal memiliki batas panjang dan jejak debugger menunjukkan validasi URL ringan berjalan di main thread. Tes database berkas selesai dalam sekitar 0,7 detik untuk keseluruhan kasus fixture, bukan waktu satu operasi. Leak profiler dan profiling berkelanjutan belum diukur. [Pengukuran perangkat](evidence/performance.txt)

## Security review

- Key yang aktif tidak ditemukan dalam isi APK debug maupun release. File lingkungan mode 0600, diabaikan Git, dan bukan tracked file. Scanner riwayat memeriksa pola credential tanpa mencetak nilai.
- APK debug hanya mengizinkan cleartext ke 10.0.2.2. XML APK release menolaknya. Build release membutuhkan origin HTTPS bila akses backend diaktifkan. Tidak ada trust manager permisif atau pengabaian pemeriksaan hostname.
- Activity publik aplikasi terbatas pada launcher dan penerima share dengan validasi runtime. Receiver AndroidX ProfileInstaller memerlukan izin DUMP. Kamera opsional pada manifest. Pwned Passwords hanya mengirim prefix melalui HTTPS.
- Backend membatasi JSON, waktu, dan laju. Outbound HTTPS memakai DNS yang dipatok pada alamat publik dan menolak redirect. Tes SSRF hanya menguji kebijakan lokal dan fixture.
- Audit npm melaporkan nol kerentanan dan OSV tidak mengembalikan advisori pada 135 modul Maven runtime release yang berhasil dipetakan. Ini merupakan hasil pemindaian pada saat QA.
- Teks asli, password, dan token tidak disimpan di History. Room menyimpan ringkasan, serta database dan DataStore dikecualikan dari backup/transfer.

[Bukti konfigurasi APK](evidence/apk-security.txt) · [Audit dependensi](evidence/dependency-audit.txt)

## Aksesibilitas dan keterbatasan

Walkthrough layar light dan dark lulus. Preferensi mengikuti sistem diuji melalui pemilihan dan pemulihan Activity. Label QR serta tombol kamera dan galeri tetap terlihat dan aktif pada skala font 150%. Rasio palet yang diperiksa pada kombinasi teks utama, teks sekunder, latar dan teks tombol berkisar 4,56:1–18,41:1. Ini adalah pemeriksaan pasangan warna terpilih. Risk level tersedia sebagai teks. Pemeriksaan mencakup navigasi kembali, keyboard, scrolling, dialog hapus, loading dan empty state. Sesi TalkBack menyeluruh, seluruh skala font, dan pengujian tablet fisik belum dilakukan.

Debug APK terpasang dan telah menjalani regresi di Pixel 7. APK release berhasil dibuat tanpa tanda tangan dan belum dikonfigurasi untuk lingkungan produksi. Untuk demo, gunakan debug dengan backend lokal. [Bukti UI dan hasil tes](evidence/)

## Finalisasi setelah d085e76

Build debug, release unsigned, dan instrumentasi berhasil. Unit Android 28 lulus, 0 gagal, 0 dilewati. Lint akhir 0 error dan 63 warning. Aturan backup API 26–30 dipaketkan pada kedua APK. Android 12+ tetap memakai aturan modern. Resource teks Dashboard, History, dan hasil online diperbaiki tanpa perubahan naskah antarmuka. [Tinjauan lint](evidence/lint-final-review.md) · [Build dan audit APK](evidence/final-build-and-apk.txt)

Audit memeriksa pola credential, file sensitif, dan kecocokan persis dengan key aktif pada isi APK serta Git. Pemeriksaan tidak menemukan key atau credential yang cocok. Password publik untuk pengujian dan label seperti “Password Analyzer” adalah bagian dari kasus uji dan antarmuka. Audit ini mencakup signature yang diperiksa dan file yang dapat dibaca.

### Verifikasi perangkat

- **Passed.** Penolakan izin kamera mempertahankan aksi Choose image. Pixel 7 QA dengan kamera depan dan belakang dimatikan menampilkan Camera unavailable, mempertahankan aksi Choose image, dan tidak membuka klien kamera ScamGuard. [Penolakan izin](evidence/qr-permission-denied.png) · [Kamera tidak tersedia](evidence/qr-no-camera.png)
- **Passed untuk fokus Back.** TalkBack terikat, touch exploration aktif, dan bingkai fokus muncul pada tombol Back. Percobaan swipe, shortcut keyboard, dan eksplorasi sentuh belum memverifikasi urutan fokus penuh atau keluaran suara. Pengaturan accessibility emulator utama dipulihkan. [Fokus TalkBack](evidence/talkback-back-focus.png)
- **Passed pada verifikasi sebelumnya.** Pengujian UI tema terang dan gelap, skala font QR 150%, label risiko tekstual, dan pemeriksaan kontras pasangan warna terpilih. Fallback decode QR dari gambar memakai callback picker terkontrol dan decoder sungguhan. [QR pada skala font 150%](evidence/qr-font-150.png)

- **Passed untuk decoding.** Android Emulator memakai kamera belakang mode imagefile dengan [fixture QR](evidence/qr-camera-fixture.png) yang hanya memuat URL publik example.org. CameraX dan ML Kit menampilkan URL dari feed live, beserta aksi Review in URL Scanner. Putaran sebelumnya gagal mendeteksi fixture yang terpotong dan sempat terblokir oleh System UI emulator. [Hasil decode](evidence/qr-virtual-camera-decoded.png) · [Fixture lama di preview](evidence/qr-virtual-camera-cropped.png)
- **Passed untuk perilaku torch pada kamera virtual tanpa flash.** Saat feed imagefile menampilkan preview aktif, aksi flashlight tidak ditampilkan. Profil front-only emulated mengiklankan flash, sehingga percobaan itu gagal memenuhi prasyarat skenario tanpa flash. [Preview kamera virtual](evidence/qr-virtual-camera-cropped.png)
- **Unverified.** Kamera dan torch pada perangkat Android fisik, urutan fokus penuh dan audio TalkBack, pemulihan backup pada perangkat API 26–30, tablet fisik, dan TLS produksi. APK release tetap unsigned.

- **Passed untuk pelepasan kamera dan navigasi hasil.** CameraService mencatat DISCONNECT dan daftar klien aktif kosong setelah decode. Review in URL Scanner membawa URL yang sama ke kolom input. Pengecekan pertama keliru memasukkan peristiwa historis sebagai klien aktif. Uji ulang membaca bagian klien aktif secara terpisah. [Pemeriksaan perangkat](evidence/final-device-checks.txt) · [Review URL](evidence/qr-virtual-camera-url-review.png)

### Hasil regresi terarah dan keputusan

Tiga tes UI untuk History serta tema terang dan gelap lulus. Tes hybrid pertama dilewati karena opt-in belum diberikan. Dua percobaan berikutnya gagal pada pemilihan root dialog persetujuan Espresso. Setelah matcher mengarah langsung ke dialog, tes hybrid dengan integrasi langsung RDAP dan Safe Browsing lulus. [Regresi akhir](evidence/final-targeted-tests.txt)

**Phase 6 completed with documented limitations.** Pemeriksaan akhir tidak menemukan masalah aplikasi kritis atau credential yang cocok dengan pola audit. Cakupan fisik dan TalkBack penuh tetap terbuka sebagai keterbatasan verifikasi. APK debug siap untuk demo di emulator. Phase 7 siap dimulai setelah instruksi pengguna.

## Verifikasi serah terima Phase 7

| Pemeriksaan | Status | Catatan |
| --- | --- | --- |
| APK debug untuk distribusi lokal | Passed | SHA-256 sama dengan APK Phase 6 terverifikasi. Perubahan Android hanya hook screenshot dalam APK instrumentasi. |
| Build instrumentasi | Passed | `assembleDebugAndroidTest` berhasil untuk hook bukti QR gambar. |
| QR dari gambar | Passed | Satu kasus Espresso yang sudah ada lulus pada Pixel 7. Callback Photo Picker dikendalikan, dan gambar sintetis didekode oleh aplikasi. |
| Pemilihan fixture lewat Photo Picker asli | Blocked | Picker emulator tidak mengekspos nama file yang bisa diidentifikasi secara andal. |
| Password breach | Passed | Tes yang sudah ada dijalankan dua kali untuk mengambil bukti. Screenshot kedua memperlihatkan respons Pwned Passwords untuk fixture publik. |
| Backend helper | Passed | Kompilasi TypeScript dan health HTTP 200 pada port loopback sementara. Health port demo 3000 juga mengembalikan status OK dan Safe Browsing CONFIGURED. |
| Splash, alat, History, Share dan offline | Captured | Tangkapan layar aktual berdasarkan input aman. Satu percobaan banner offline belum terlihat karena jaringan masih tersedia, lalu screenshot berhasil setelah Wi-Fi dinonaktifkan bersama mode pesawat. |

Rerun Phase 7 di atas terpisah dari baseline. Tidak ada kasus otomatis unik baru. Laporan baseline, keterbatasan Phase 6, dan audit dependensi tetap berlaku untuk sumber aplikasi yang sama. [Verifikasi serah terima](evidence/phase-7-verification.txt) · [Indeks screenshot](screenshots/README.md)

## Phase 8 — release cloud

Build release final berhasil dan signature v2/v3 terverifikasi. Sebanyak 28 unit test Android dan 17 tes backend lulus. Pixel 7 dengan APK release menuntaskan tiga tes online dan satu tes offline dengan backend lokal dihentikan. Kasus online mencakup koneksi HTTPS, Domain Inspector, hybrid Safe Browsing dan RDAP, penyimpanan hasil gabungan ke Room, serta Pwned Passwords langsung dari perangkat.

Endpoint publik mengembalikan HTTP 400 dan 413 secara tepat. Kuota global terverifikasi di cloud dengan fixture .invalid. Percobaan publik terbatas belum menampilkan HTTP 429 dari limiter edge. HTTP 429 terverifikasi di workerd lokal. Registry .org sempat memberi rate limit dan kasus .com berhasil. Angka CPU dan memori adalah sampel agregat awal. [Bukti Phase 8](evidence/phase-8-verification.txt) · [Metrik Cloudflare](https://developers.cloudflare.com/workers/observability/metrics-and-analytics/)

## Release 0.2.0 — pembaruan UAT

| Pemeriksaan | Status | Bukti |
| --- | --- | --- |
| Build Kotlin/XML release dan APK instrumentasi | Passed | Gradle berhasil. 33 unit test release lulus, termasuk variasi pesan dan fallback model. |
| Kualitas model dan hybrid | Passed pada fixture | Hybrid meraih akurasi 91,7% dan F1 0,920 pada 48 pesan sintetis held-out. Baseline 60,4% dan 0,486. Misclassification tetap ada. |
| Regresi offline | Passed | Enam tes Pixel 7 saat jaringan default none. Cakupan model terkemas dengan analisis berulang, heading aksesibel light/dark, peringatan intimidasi, riwayat password, migrasi, dan batas retry URL. |
| Regresi online | Passed | Tiga tes Pixel 7 dengan release bertanda tangan mencakup HTTPS Cloudflare, Safe Browsing v5, RDAP, dan Pwned Passwords. |
| Update dengan data lama | Passed | 0.1.0 → 0.2.0 memakai install -r. Pixel 7 mempertahankan entri URL lama yang dibuka kembali, tema gelap, serta preferensi riwayat. Android package dan sertifikat sama. |
| Alur password dari UI | Passed | Pemeriksaan baru tampil sebagai Password Analysis. Detail menampilkan kekuatan dan status breach. Badge dashboard memisahkan pemeriksaan password dari risiko phishing/URL. |
| Rerun pengambilan bukti | Passed | Pengambilan gambar pertama gagal karena folder uji diminta dari konteks APK instrumentasi. Konteks target memperbaikinya, dan keenam tes offline kemudian lulus dengan pengambilan bukti diaktifkan. |
| Lingkungan emulator | Recovered | Dialog System UI tidak merespons menutupi aplikasi saat boot pertama clone. Dialog ditutup dan UI dapat diuji. |
| Perangkat fisik dan Android 8.0 | Unverified | Manifest mempertahankan minSdk 26 dan empat ABI. Pembaruan pada ponsel fisik pengguna, performa di bawah tekanan memori perangkat lama, dan pengujian UI penuh dengan TalkBack tidak diulang. |

[Ringkasan verifikasi](evidence/v0.2.0-verification.txt) · [Evaluasi model](AI_MESSAGE_ANALYZER.md) · [Tangkapan layar](screenshots/README.md#release-020)
