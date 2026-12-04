# Pengujian PawRescue

## Hasil otomatis

| Lingkungan | Pemeriksaan yang dijalankan | Hasil |
|---|---|---|
| Gradle/JDK 17 | assembleDebug, assembleRelease, assembleDebugAndroidTest, testDebugUnitTest, lintDebug | Build berhasil. Lint 0 error. |
| JVM | Batas nama, nomor telepon, deskripsi, koordinat dan urutan status | 5 lulus |
| Firebase Auth Emulator | Registrasi, login dengan UID yang sama, password salah, email ganda, dan penggunaan ID token untuk membuat profil di Firestore | 5 lulus |
| Firestore Emulator | Hak akses profil dan role, CRUD pemilik, akses orang lain, koordinat, transisi admin, perlindungan timeline, katalog dan pengajuan adopsi | 27 lulus |
| Storage Emulator | Unggah foto, baca bagi pengguna yang masuk, tolak anonim, tolak penimpaan, kepemilikan path, tipe konten, proteksi foto aktif, dan pembersihan setelah hapus | 8 lulus |
| Android 9 API 28 | Alur registrasi, tampilan masyarakat/admin, navigasi, rotasi dan pemulihan form | 2 pengujian instrumentasi lulus |
| Android 9 + Firebase Emulator Suite | SDK Android untuk dua akun, foto, CRUD, status dengan timeline, katalog dan adopsi | 1 pengujian integrasi lulus |
| SDK Build Tools | Verifikasi sertifikat pada APK release prakonfigurasi | Tanda tangan v2 dan v3 valid |

Lihat hasil pengujian layar Android dan SDK Android pada bagian terakhir PROJECT_STATUS.md. Pengujian emulator memakai project lokal terpisah bernama `demo-pawrescue`. Data uji tidak dikirim ke project Firebase milik pengguna.

## Menjalankan kembali pengujian

1. Dari root project jalankan `./gradlew testDebugUnitTest assembleDebug assembleRelease lintDebug`. Di PowerShell gunakan `.\gradlew.bat`.
2. Untuk uji layanan, gunakan Node.js dan Firebase CLI. Versi yang digunakan untuk pemeriksaan ini adalah CLI 13.35.1, Firebase JS 11.1.0, dan rules-unit-testing 4.0.1. Jalankan perintah berikut pada project uji lokal. Suite Firestore membersihkan database emulator **demo-pawrescue** sebelum pengujian.
3. Untuk UI, pasang emulator Android atau hubungkan HP uji. Jalankan `./gradlew connectedDebugAndroidTest`. Gunakan build prakonfigurasi untuk pemeriksaan tampilan tanpa koneksi cloud. Pengujian lintas layanan pada Android hanya dijalankan jika argumen `testServices=true` diberikan.

```sh
cd tests/rules
npm ci
cd ../..
firebase emulators:exec --config firebase.test.json --project demo-pawrescue --only auth,firestore,storage,hosting "node tests/rules/auth.mjs && node tests/rules/firestore.mjs && node tests/rules/storage.mjs"
```

Untuk menguji repository Android terhadap emulator layanan, jalankan `firebase emulators:start` dengan opsi konfigurasi, project, dan layanan yang sama. Di terminal kedua gunakan `adb reverse tcp:5000 tcp:5000`, kemudian ulangi untuk port 8080, 9099 dan 9199. Jalankan `./gradlew connectedDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.testServices=true`. Hosting Emulator menyediakan konfigurasi uji dari CLI. Pengujian menggunakan SDK Android dan akun sementara. Koneksi HTTP dibatasi ke loopback pada build debug. Release menggunakan konfigurasi project milik pengguna.

## Checklist penerimaan sebelum UAS

Centang setelah mencoba pada **APK release yang sudah dikonfigurasi**.

| Selesai | Langkah | Hasil yang harus terlihat |
|---|---|---|
| ☐ | Daftar, coba email ganda, password pendek, dan konfirmasi berbeda | Akun valid masuk sebagai user. Masukan salah mendapat pesan. |
| ☐ | Login email, tutup-buka, dan logout, lalu tekan Back | Sesi valid kembali ke beranda/admin. Setelah logout, layar privat meminta login. |
| ☐ | Login Google pada APK release | Pemilih akun terbuka. Profil dibuat atau diambil dengan UID yang benar. |
| ☐ | Ambil foto kamera dan pilih gambar galeri. Batalkan salah satunya | Preview tampil. Pembatalan mempertahankan form. |
| ☐ | Izinkan GPS. Pilih lokasi, geser pin, dan konfirmasi | Peta form menampilkan titik yang sama. Teks menampilkan alamat atau koordinat. |
| ☐ | Tolak izin GPS, pilih titik manual. Matikan lokasi perangkat | Form tetap dapat diisi dan laporan bisa dikirim dengan titik manual. |
| ☐ | Putar HP saat mengisi laporan dan setelah memilih foto/titik | Isian teks, pilihan, foto dan koordinat dipertahankan. |
| ☐ | Kirim laporan dengan foto dan semua field wajib | Dokumen, foto, riwayat Menunggu dan data pemilik cocok. |
| ☐ | Edit lalu hapus laporan uji yang masih Menunggu | Daftar, detail dan peta ikut berubah. Batal pada konfirmasi mempertahankan laporan. |
| ☐ | Cari berdasarkan jenis/alamat, gabungkan filter, cari istilah tanpa hasil | Hasil sesuai pencarian dan empty state muncul saat kosong. |
| ☐ | Ketuk marker dan kartu bawah | Foto, status dan detail sesuai laporan yang dipilih. |
| ☐ | Gunakan akun lain untuk melihat laporan | Pengguna biasa hanya dapat mengedit/menghapus laporan miliknya yang menunggu. |
| ☐ | Admin verifikasi, proses, lalu selesaikan dengan catatan | Timeline berurutan, statistik dan notifikasi dalam aplikasi diperbarui. |
| ☐ | Dua relawan membuka versi laporan yang sama, lalu mengubah status | Perubahan lama ditolak atau UI menampilkan status terbaru. |
| ☐ | Tambah katalog DEMO dua kali, cari dan ajukan dua kali untuk hewan yang sama | Foto katalog tersedia, data demo dikenali, maksimal satu dokumen pengajuan per akun/hewan. |
| ☐ | Ubah nama/telepon, periksa profil dan riwayat, matikan/nyalakan notifikasi | Data dan preferensi berubah untuk akun yang benar. |
| ☐ | Putuskan internet saat masuk atau menyimpan. Sambungkan kembali dan coba lagi | Ada status proses/gagal. Hasil transaksi tidak menggandakan laporan. |
| ☐ | Uji HP kecil, landscape, keyboard terbuka dan navigasi gestur | Field, tombol kirim dan menu bawah dapat dijangkau melalui scroll. |
| ☐ | Pasang dari tautan yang akan diberikan ke dosen | APK terpasang dan akun penguji berhasil menuntaskan satu alur pelaporan. |
