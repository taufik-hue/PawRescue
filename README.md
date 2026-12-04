# PawRescue

PawRescue adalah aplikasi Android untuk melaporkan hewan terlantar atau terluka. Pengguna dapat mengirim foto dan lokasi penemuan, lalu mengikuti perkembangan laporan sampai hewan selesai ditangani. Hewan yang membutuhkan rumah baru dapat didaftarkan untuk adopsi oleh admin.

## Pelaporan dan penanganan

Setiap laporan memuat jenis hewan, kondisi, deskripsi, foto, dan titik penemuan di peta. Selama statusnya **Menunggu**, pelapor dapat mengedit atau menghapus laporannya. Laporan dapat dicari berdasarkan nama hewan atau disaring berdasarkan status.

Admin memeriksa laporan dan mencatat tindakan yang diambil. Dari titik penemuan, admin dapat mencari klinik hewan atau petshop terdekat melalui Google Maps. Riwayat laporan menampilkan urutan **Menunggu → Diverifikasi → Diproses → Selesai**. Untuk menyelesaikan laporan, admin mengisi hasil penanganan dan melampirkan foto bukti yang dapat dilihat pelapor.
## Cara instalasi

### 1. Memasang APK di HP Android

1. Unduh atau salin file `PawRescue-Prakonfigurasi.apk` ke HP Android.
2. Buka aplikasi **File**, cari APK di folder tempat file disimpan, lalu ketuk file tersebut.
3. Jika muncul permintaan izin, pilih **Setelan**, aktifkan **Izinkan dari sumber ini**, lalu kembali ke layar pemasangan.
4. Ketuk **Instal**. Setelah selesai, ketuk **Buka** untuk menjalankan PawRescue.
5. Pastikan HP terhubung ke internet agar dapat masuk dan mengakses data laporan.

### 2. Menjalankan proyek melalui Android Studio

1. Unduh kode sumber PawRescue. Jika berbentuk ZIP, ekstrak terlebih dahulu.
2. Buka Android Studio, pilih **Open**, lalu pilih folder yang berisi `settings.gradle.kts` atau `settings.gradle`.
3. Jika menggunakan Firebase atau kunci Google Maps milik sendiri, ikuti [panduan Firebase](FIREBASE_SETUP.md) dan [panduan Google Maps](GOOGLE_MAPS_SETUP.md).
4. Tunggu sinkronisasi Gradle selesai. Jika diminta, pasang komponen Android SDK yang diperlukan.
5. Jalankan emulator melalui **Device Manager**, atau sambungkan HP melalui USB dengan **USB debugging** aktif.
6. Pilih perangkat pada toolbar Android Studio, lalu klik **Run ▶**. PawRescue akan terpasang dan terbuka di perangkat tersebut.

## Adopsi

Jika hewan sudah selesai ditangani dan siap diadopsi, admin dapat menerbitkannya ke katalog. Nama, jenis hewan, dan foto awal berasal dari laporan. Admin melengkapi perkiraan umur, jenis kelamin, dan keterangan adopsi.

Pengguna mengajukan adopsi dengan mengisi nama, nomor telepon, dan alasan ingin merawat hewan. Melalui menu **Adopsi**, admin dapat meninjau, menyetujui, atau menolak pengajuan. Setelah satu pengajuan disetujui, hewan keluar dari katalog yang tersedia. Pemohon dapat melihat keputusan melalui **Pengajuan Adopsi Saya**.

## Teknologi

Aplikasi menggunakan Kotlin dan layout XML. Firebase Authentication mengelola akun pengguna dan admin. Cloud Firestore menyimpan laporan, foto, riwayat penanganan, dan pengajuan adopsi. Maps SDK for Android menampilkan lokasi penemuan hewan.

Proyek UAS mata kuliah Mobile Programming.
