# Quality Assurance Report — ScamGuard Phase 6

## Lingkungan dan metode

- Workspace lokal ScamGuard, versi aplikasi 0.1.0. Baseline API terverifikasi pada commit `1b8d4de`. Laporan ini mencakup perubahan QA yang dikemas pada APK dengan hash di [build-and-lint.txt](evidence/build-and-lint.txt).
- MacBook Air Apple Silicon, macOS 27.0.1, Node.js 20.20.2, JDK 25 bundel Android Studio, Gradle 9.3.1 dan AGP 9.1.1.
- Pixel 7 AVD ARM64, Android 17 API 37.2, emulator 37.3.10.0. Pemeriksaan dilakukan pada build debug, melalui UI, ADB, JUnit, AndroidX Test, Espresso, Logcat dan debugger JDWP.
- Fixture memakai domain publik contoh, URL uji resmi Google, QR sintetis, dan password demo. Mock hanya dipakai dalam tes. Hasil provider langsung tercatat terpisah.
- Build Android melalui assembleDebug, assembleRelease, testDebugUnitTest, lintDebug dan connectedDebugAndroidTest. Backend melalui npm test, npm audit, proses server nyata, serta permintaan loopback.

## Hasil pengujian

| Putaran | Dipilih | Lulus | Gagal | Dilewati |
| --- | ---: | ---: | ---: | ---: |
| Android JUnit | 28 | 28 | 0 | 0 |
| Backend Node/TAP | 17 | 17 | 0 | 0 |
| AndroidX/Espresso online | 18 | 17 | 0 | 1 |
| Backend dihentikan | 1 | 1 | 0 | 0 |
| Pixel 7 dalam mode pesawat | 10 | 10 | 0 | 0 |
| Pengambilan bukti Espresso | 8 | 8 | 0 | 0 |
| **Total eksekusi yang dipilih** | **82** | **81** | **0** | **1** |

Perhitungan ini mencakup pengulangan. Tes fallback dilewati pada putaran online dan lulus pada putaran tersendiri dengan backend dihentikan serta mode pesawat. Tidak ada kasus otomatis yang terblokir pada rangkaian akhir. Skenario manual terbatas dicatat di bagian akhir. Cakupan baris kode belum diukur. Android Lint melaporkan **0 error dan 72 warning**, terutama sumber daya, versi dependensi, dan lokalisasi.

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

## Putusan QA

Alur aplikasi utama dapat didemonstrasikan pada APK debug, dengan alternatif pemindaian gambar yang menguji decoder sungguhan dan review URL pada Pixel 7. Tidak ada kegagalan kritis yang teramati dalam suite akhir dan audit terarah. Ada batas verifikasi yang mencegah klaim QA penuh.

- Decoding QR dari feed kamera live masih terblokir. CameraX membuka preview dan melepas perangkat. Dua percobaan menempatkan gambar QR di kamera virtual tidak membuat kode terbaca. Percobaan menyalakan salinan Pixel 7 dengan input gambar dihentikan emulator karena instance AVD lain masih aktif. Kamera fisik dan torch belum tersedia untuk tes ini.
- Kondisi perangkat tanpa sensor kamera belum diuji langsung. Penolakan izin diuji dan memperlihatkan alternatif galeri. Review kode mengonfirmasi jalur Camera unavailable.
- Jalur picker otomatis menggunakan callback terkontrol; decode gambar dan navigasi review dijalankan sungguhan di emulator. Sesi penuh TalkBack dan output suara masih tertunda. Sistem sempat mengaktifkan touch exploration, namun keterikatan layanan dan fokus sepanjang alur belum diverifikasi.
- Pengujian perangkat API minimum, tablet fisik dan TLS yang sudah dideploy ke backend produksi belum dilakukan. Build release unsigned tetap artefak verifikasi lokal.

Untuk melengkapi bukti kamera, buka QR Scanner di perangkat Android fisik, izinkan kamera, lalu arahkan ke kode QR contoh yang berisi https://example.org/. Rekam status berhasil, review yang tampil, dan tombol **Review in URL Scanner**. Untuk TalkBack, aktifkan pembaca layar dan rekam urutan fokus saat membuka QR Scanner, membaca status, serta kembali ke Dashboard. Gunakan rekaman pengujian asli dan data contoh saja.

Phase 6 masih memuat verifikasi perangkat yang tertunda. Phase 7 belum dimulai.
