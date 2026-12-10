# RONDAKU — Android starter project

Versi: 0.1.0 (starter/prototype)

## Build APK melalui GitHub Actions

1. Upload isi folder `RONDAKU` ke repository GitHub pada branch `main`.
2. Buka tab **Actions** pada repository.
3. Pilih workflow **Build RONDAKU APK**.
4. Tekan **Run workflow** jika workflow belum berjalan otomatis setelah push.
5. Setelah selesai, buka hasil run dan unduh artifact **RONDAKU-debug-apk**.
6. Ekstrak ZIP artifact dan pasang `app-debug.apk` pada HP Android untuk pengujian.

## Yang sudah disiapkan
- Proyek Android native Kotlin + Jetpack Compose.
- Kerangka layar Beranda, Jadwal, Rekap, dan Admin.
- Database lokal Room untuk menyimpan catatan absensi.
- Desain awal navy blue dan gold.
- Izin kamera dan internet di manifest.
- Workflow GitHub Actions untuk build APK debug di cloud.

## Yang BELUM aktif (jangan dipakai untuk absensi resmi)
- Kamera dan pengambilan frame.
- Pendaftaran wajah dan pencocokan identitas biometrik.
- Liveness / anti-foto dan anti-video.
- Login warga dan akun admin yang aman.
- Server pusat, API, serta worker sinkronisasi.
- Jadwal/nama warga final.

Tombol vermuk saat ini hanya menampilkan pemberitahuan. Deteksi wajah saja tidak membuktikan identitas; pencocokan biometrik dan uji liveness harus selesai sebelum status hadir dapat disahkan.

## Catatan keamanan
Sebelum dipakai warga, wajib ada persetujuan anggota untuk pemrosesan data wajah, pemberitahuan tujuan, pembatasan akses admin, enkripsi, masa retensi/penghapusan, dan alternatif absensi manual bagi anggota yang tidak dapat memakai verifikasi wajah.
