# Bukti verifikasi Phase 6

Berkas di sini berasal dari build, pengujian, dan emulator Pixel 7. Screenshot memperlihatkan data contoh atau keadaan kosong. Hasil tes berupa ringkasan yang diturunkan dari keluaran JUnit, AndroidX Test, dan TAP. Laporan mentah tetap berada di direktori build lokal dan tidak menyertakan kredensial dalam Git.

Lihat [QA report](../QA_REPORT.md) untuk cakupan dan batas pengujian, serta [pemetaan kriteria](../ACADEMIC_REQUIREMENTS.md) untuk lokasi implementasi Activities, Intents dan pustaka AndroidX.

APK debug dibuat di `android/app/build/outputs/apk/debug/app-debug.apk`. APK release tanpa tanda tangan ada di `android/app/build/outputs/apk/release/app-release-unsigned.apk`. Keduanya tidak dilacak Git. Gunakan hash pada laporan build untuk memastikan artefak yang benar.

Finalisasi setelah baseline d085e76 dirangkum dalam [tinjauan lint](lint-final-review.md) dan [build serta audit APK akhir](final-build-and-apk.txt). Hash di laporan build akhir berlaku untuk artefak terbaru.

[Regresi terarah akhir](final-targeted-tests.txt) mencatat percobaan lulus, gagal dan dilewati. Bukti perangkat mencakup [decode kamera virtual](qr-virtual-camera-decoded.png), [penolakan izin](qr-permission-denied.png), [fallback tanpa kamera](qr-no-camera.png), dan [fokus Back TalkBack](talkback-back-focus.png).

## Release 0.2.0

[Evaluasi held-out](message-model-evaluation.txt) memuat perbandingan empat pendekatan dan hasil per bahasa serta kategori. [Verifikasi release](v0.2.0-verification.txt) merangkum upgrade, regresi dan pemeriksaan APK. [Tangkapan layar baru](../screenshots/README.md#release-020) menggunakan fixture sintetis di Pixel 7.

[Investigasi artefak 0.2.0 dan 0.2.1](v0.2.1-distribution-verification.txt) mencatat hash file distribusi dan APK yang terpasang, metadata dan resource hasil kompilasi, hasil UI, serta tes offline dan kueri penyimpanan.
