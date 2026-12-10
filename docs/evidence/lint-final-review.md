# Android Lint — tinjauan akhir Phase 6

Baseline commit `d085e76` memiliki 72 warning. Build ulang dengan `lintDebug` menghasilkan **0 error, 63 warning**. Pemeriksaan Lint tetap aktif.

| Kategori | Sebelum | Sesudah | Prioritas dan dampak | Keputusan |
| --- | ---: | ---: | --- | --- |
| DataExtractionRules | 1 | 0 | Tinggi, privasi data lokal pada Android 8–11 | Tambahkan aturan backup lama yang mengecualikan database dan DataStore. Backup tetap dinonaktifkan di manifest dan aturan modern tetap tersedia untuk Android 12+. |
| SetTextI18n | 6 | 0 | Sedang, teks dan label yang dibaca layanan aksesibilitas | Pindahkan label Dashboard, History, dan hasil online yang ditandai ke resource. Teks Inggris tetap sama. |
| PluralsCandidate | 1 | 0 | Rendah, tata bahasa | Hapus resource batas karakter yang tidak direferensikan. Resource jumlah hasil QR sudah mendukung bentuk tunggal dan jamak. |
| UnusedResources | 39 | 38 | Rendah, ukuran serta pemeliharaan | Satu string lama ikut dihapus. Sisa terdiri dari 27 string, 6 warna, 4 drawable, dan 1 layout. Pembersihan aset terpisah akan memerlukan verifikasi pemakaian dan visual. |
| GradleDependency, NewerVersionAvailable, AndroidGradlePluginVersion | 20 | 20 | Rendah untuk build ini, pemeliharaan | Temuan menyatakan versi lebih baru. Audit dependensi pada baseline sudah selesai dan dependency graph tidak diubah dalam finalisasi. |
| UseKtx | 2 | 2 | Rendah, preferensi gaya | Pertahankan dua `Uri.parse` yang masih didukung. Tidak ada temuan penggunaan API usang dalam laporan. |
| ObsoleteSdkInt | 1 | 1 | Rendah, organisasi resource | Ikon adaptif masih dikemas pada folder v26. SDK minimum juga 26, sehingga resource dipilih pada versi Android yang didukung. |
| Overdraw | 1 | 1 | Rendah, potensi kerja gambar tambahan | Shell dan tema memasang latar yang sama. Pertahankan lapisan saat ini sampai ada alasan performa dan pemeriksaan transisi jendela. |
| UselessParent | 1 | 1 | Rendah, kedalaman view | Pertahankan panel pemilihan tema beserta struktur dan binding-nya. |

Lint akhir tidak melaporkan warning terkait kamera, kebocoran resource, label aksesibilitas, atau API usang. Lint memeriksa kode dan resource secara statis. Temuan perangkat dicatat terpisah.

[Dokumentasi aturan backup Android](https://developer.android.com/identity/data/autobackup)
